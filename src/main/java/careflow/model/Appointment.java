package careflow.model;

import java.time.LocalDate;
import java.time.LocalTime;

public class Appointment implements Identifiable {
    private String id;
    private final String patientId;   // stored as ids, like a foreign key
    private final String doctorId;
    private LocalDate date;
    private LocalTime time;
    private AppointmentStatus status;

    // The service validates first. A new appointment always starts BOOKED.
    public Appointment(String id, String patientId, String doctorId, LocalDate date, LocalTime time) {
        this.id = id;
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.date = date;
        this.time = time;
        this.status = AppointmentStatus.BOOKED;
    }

    @Override
    public String getId() {
        return id;
    }

    @Override
    public void setId(String id) {
        this.id = id;
    }

    public String getPatientId() {
        return patientId;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public LocalDate getDate() {
        return date;
    }

    public LocalTime getTime() {
        return time;
    }

    public AppointmentStatus getStatus() {
        return status;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public void setTime(LocalTime time) {
        this.time = time;
    }

    // Only AppointmentService should call this, after the State object allowed the move
    public void setStatus(AppointmentStatus status) {
        this.status = status;
    }

    // A cancelled appointment frees its slot. Every other status keeps it.
    public boolean holdsSlot() {
        return status != AppointmentStatus.CANCELLED;
    }
}
