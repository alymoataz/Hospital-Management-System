package careflow.service;

import careflow.model.Appointment;
import careflow.model.AppointmentStatus;
import careflow.model.Doctor;
import careflow.model.Patient;
import careflow.storage.FileHandler;
import careflow.util.StorageException;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

public class AppointmentService {
    private static final String SAVE_FAILED =
            "Could not save the change. No changes were made. Please try again.";

    private final String fileName;
    private final ArrayList<Appointment> appointments;
    private final PatientService patients;
    private final DoctorService doctors;
    private final Clock clock;   // passed in so tests can fake "now"

    public AppointmentService(PatientService patients, DoctorService doctors) {
        this("appointments", patients, doctors, Clock.systemDefaultZone());
    }

    public AppointmentService(String fileName, PatientService patients,
                              DoctorService doctors, Clock clock) {
        this.fileName = fileName;
        this.patients = patients;
        this.doctors = doctors;
        this.clock = clock;
        this.appointments = FileHandler.load(fileName);
    }

    // ---------- book ----------
    // Returns error messages. Empty list = booked.
    public synchronized List<String> book(String patientId, String doctorId,
                                          LocalDate date, LocalTime time) {
        Optional<Patient> patient = patients.findById(patientId);
        if (patient.isEmpty()) {
            return List.of("Patient not found.");
        }
        if (!patient.get().isActive()) {
            return List.of("This patient is inactive and cannot book appointments.");
        }
        List<String> errors = checkTarget(doctorId, date, time, null);
        if (!errors.isEmpty()) {
            return errors;
        }

        Appointment appointment = new Appointment(FileHandler.nextId("A", appointments),
                patientId, doctorId, date, time);
        appointments.add(appointment);
        if (!trySave()) {
            appointments.remove(appointment);   // undo
            return List.of(SAVE_FAILED);
        }
        return List.of();
    }

    // ---------- reschedule (same doctor, new date/time) ----------
    public synchronized List<String> reschedule(String id, LocalDate newDate, LocalTime newTime) {
        Optional<Appointment> found = findById(id);
        if (found.isEmpty()) {
            return List.of("Appointment not found.");
        }
        Appointment appointment = found.get();
        if (!AppointmentState.of(appointment.getStatus()).canReschedule()) {
            return List.of("Only a BOOKED appointment can be rescheduled. This one is "
                    + appointment.getStatus() + ".");
        }
        // the appointment's own slot is ignored, so it can't clash with itself
        List<String> errors = checkTarget(appointment.getDoctorId(), newDate, newTime, id);
        if (!errors.isEmpty()) {
            return errors;
        }

        LocalDate oldDate = appointment.getDate();
        LocalTime oldTime = appointment.getTime();
        appointment.setDate(newDate);
        appointment.setTime(newTime);
        if (!trySave()) {
            appointment.setDate(oldDate);   // undo
            appointment.setTime(oldTime);
            return List.of(SAVE_FAILED);
        }
        return List.of();
    }

    // ---------- status changes (each one asks the State object) ----------
    public synchronized List<String> cancel(String id) {
        return transition(id, "cancel", AppointmentState::cancel);
    }

    public synchronized List<String> markNoShow(String id) {
        return transition(id, "mark as no-show", AppointmentState::markNoShow);
    }

    // The next three are called by P3's queue and consultation code
    public synchronized List<String> checkIn(String id) {
        return transition(id, "check in", AppointmentState::checkIn);
    }

    public synchronized List<String> startConsultation(String id) {
        return transition(id, "start", AppointmentState::start);
    }

    public synchronized List<String> complete(String id) {
        return transition(id, "complete", AppointmentState::complete);
    }

    private List<String> transition(String id, String action,
                                    Function<AppointmentState, AppointmentStatus> move) {
        Optional<Appointment> found = findById(id);
        if (found.isEmpty()) {
            return List.of("Appointment not found.");
        }
        Appointment appointment = found.get();
        AppointmentStatus old = appointment.getStatus();

        AppointmentStatus next = move.apply(AppointmentState.of(old));
        if (next == null) {
            return List.of("Cannot " + action + " an appointment that is " + old + ".");
        }
        appointment.setStatus(next);
        if (!trySave()) {
            appointment.setStatus(old);   // undo
            return List.of(SAVE_FAILED);
        }
        return List.of();
    }

    // ---------- queries ----------
    public synchronized Optional<Appointment> findById(String id) {
        if (id == null) {
            return Optional.empty();
        }
        for (Appointment a : appointments) {
            if (a.getId().equalsIgnoreCase(id.trim())) {
                return Optional.of(a);
            }
        }
        return Optional.empty();
    }

    public synchronized List<Appointment> getAll() {
        return new ArrayList<>(appointments);
    }

    public synchronized List<Appointment> getByDate(LocalDate date) {
        List<Appointment> result = new ArrayList<>();
        for (Appointment a : appointments) {
            if (a.getDate().equals(date)) {
                result.add(a);
            }
        }
        result.sort(Comparator.comparing(Appointment::getTime));
        return result;
    }

    public synchronized List<Appointment> getByDoctorAndDate(String doctorId, LocalDate date) {
        List<Appointment> result = new ArrayList<>();
        for (Appointment a : appointments) {
            if (a.getDoctorId().equals(doctorId) && a.getDate().equals(date)) {
                result.add(a);
            }
        }
        result.sort(Comparator.comparing(Appointment::getTime));
        return result;
    }

    public synchronized List<Appointment> getByPatient(String patientId) {
        List<Appointment> result = new ArrayList<>();
        for (Appointment a : appointments) {
            if (a.getPatientId().equals(patientId)) {
                result.add(a);
            }
        }
        result.sort(Comparator.comparing(Appointment::getDate).thenComparing(Appointment::getTime));
        return result;
    }

    // Find a booked appointment that is eligible for today's check-in.
    public synchronized Optional<Appointment> findCheckInAppointment(
            String patientId, String doctorId, LocalDate date) {

        for (Appointment appointment : appointments) {
            if (appointment.getPatientId().equals(patientId)
                    && appointment.getDoctorId().equals(doctorId)
                    && appointment.getDate().equals(date)
                    && appointment.getStatus() == AppointmentStatus.BOOKED) {

                return Optional.of(appointment);
            }
        }

        return Optional.empty();
    }

    // ---------- helpers ----------
    // All the checks a doctor/date/time must pass. excludeId lets a reschedule ignore itself.
    private List<String> checkTarget(String doctorId, LocalDate date, LocalTime time, String excludeId) {
        if (date == null || time == null) {
            return List.of("Choose a date and a time slot.");
        }
        Optional<Doctor> doctor = doctors.findById(doctorId);
        if (doctor.isEmpty()) {
            return List.of("Doctor not found.");
        }
        if (!doctor.get().isActive()) {
            return List.of("This doctor is inactive and cannot take appointments.");
        }
        if (!doctor.get().getWorkingSchedule().isWorkingTime(date, time)) {
            return List.of("The selected time is outside the doctor's working hours.");
        }
        if (LocalDateTime.of(date, time).isBefore(LocalDateTime.now(clock))) {
            return List.of("Cannot book an appointment in the past.");
        }
        if (slotTaken(doctorId, date, time, excludeId)) {
            return List.of("This slot is already booked.");
        }
        return List.of();
    }
    public synchronized List<LocalTime> getFreeSlots(String doctorId, LocalDate date) {
        List<LocalTime> free = new ArrayList<>();
        Optional<Doctor> doctor = doctors.findById(doctorId);
        if (doctor.isEmpty() || date == null) {
            return free;
        }
        for (LocalTime slot : doctor.get().getWorkingSchedule().generateSlots(date)) {
            if (!slotTaken(doctorId, date, slot, null)) {
                free.add(slot);
            }
        }
        return free;
    }
    private boolean slotTaken(String doctorId, LocalDate date, LocalTime time, String excludeId) {
        for (Appointment a : appointments) {
            if (a.holdsSlot()
                    && a.getDoctorId().equals(doctorId)
                    && a.getDate().equals(date)
                    && a.getTime().equals(time)
                    && (excludeId == null || !a.getId().equals(excludeId))) {
                return true;
            }
        }
        return false;
    }

    private boolean trySave() {
        try {
            FileHandler.save(fileName, appointments);
            return true;
        } catch (StorageException e) {
            return false;
        }
    }
}
