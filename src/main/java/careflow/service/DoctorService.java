package careflow.service;

import careflow.model.Department;
import careflow.model.Doctor;
import careflow.model.WorkingSchedule;
import careflow.storage.FileHandler;
import careflow.util.StorageException;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class DoctorService {
    private final String fileName;
    private final ArrayList<Doctor> doctors;
    private final DepartmentService departments;

    public DoctorService(DepartmentService departments) {
        this("doctors", departments);
    }

    public DoctorService(String fileName, DepartmentService departments) {
        this.fileName = fileName;
        this.departments = departments;
        this.doctors = FileHandler.load(fileName);
    }

    // ---------- add ----------
    public synchronized List<String> add(String name, String specialty, String departmentId,
                                         Set<DayOfWeek> days, LocalTime start, LocalTime end,
                                         int slotMinutes, double fee) {
        // schedule first: the Doctor needs a valid WorkingSchedule object
        List<String> errors = new ArrayList<>(WorkingSchedule.validate(days, start, end, slotMinutes));
        WorkingSchedule schedule = errors.isEmpty()
                ? new WorkingSchedule(days, start, end, slotMinutes) : null;
        if (schedule != null) {
            errors.addAll(Doctor.validate(name, specialty, departmentId, schedule, fee));
        }
        String deptError = departmentError(departmentId);
        if (deptError != null) {
            errors.add(deptError);
        }
        if (!errors.isEmpty()) {
            return errors;
        }

        Doctor doctor = new Doctor(FileHandler.nextId("DR", doctors), name, specialty,
                                   departmentId, schedule, fee);
        doctors.add(doctor);
        try {
            FileHandler.save(fileName, doctors);
        } catch (StorageException e) {
            doctors.remove(doctor);
            return List.of("Could not save the doctor. No changes were made. Please try again.");
        }
        return List.of();
    }

    // ---------- edit ----------
    public synchronized List<String> edit(String id, String name, String specialty,
                                          String departmentId, Set<DayOfWeek> days,
                                          LocalTime start, LocalTime end,
                                          int slotMinutes, double fee) {
        Optional<Doctor> found = findById(id);
        if (found.isEmpty()) {
            return List.of("Doctor not found.");
        }
        Doctor doctor = found.get();

        List<String> errors = new ArrayList<>(WorkingSchedule.validate(days, start, end, slotMinutes));
        String deptError = departmentError(departmentId);
        if (deptError != null) {
            errors.add(deptError);
        }
        if (!errors.isEmpty()) {
            return errors;   // nothing touched yet
        }

        // remember old values so we can undo
        String oldName = doctor.getName();
        String oldSpecialty = doctor.getSpecialty();
        String oldDepartment = doctor.getDepartmentId();
        WorkingSchedule oldSchedule = doctor.getWorkingSchedule();
        double oldFee = doctor.getConsultationFee();

        errors.addAll(doctor.setName(name));
        errors.addAll(doctor.setSpecialty(specialty));
        errors.addAll(doctor.setDepartmentId(departmentId));
        errors.addAll(doctor.setWorkingSchedule(new WorkingSchedule(days, start, end, slotMinutes)));
        errors.addAll(doctor.setConsultationFee(fee));

        if (!errors.isEmpty()) {
            restore(doctor, oldName, oldSpecialty, oldDepartment, oldSchedule, oldFee);
            return errors;
        }
        try {
            FileHandler.save(fileName, doctors);
        } catch (StorageException e) {
            restore(doctor, oldName, oldSpecialty, oldDepartment, oldSchedule, oldFee);
            return List.of("Could not save the changes. The doctor was not modified. Please try again.");
        }
        return List.of();
    }

    // ---------- deactivate / reactivate ----------
    public synchronized List<String> deactivate(String id) {
        // TODO: refuse (or warn) if the doctor has upcoming appointments
        return changeActive(id, false);
    }

    public synchronized List<String> reactivate(String id) {
        Optional<Doctor> found = findById(id);
        if (found.isPresent() && departmentError(found.get().getDepartmentId()) != null) {
            return List.of("The doctor's department is inactive. Reactivate it or move the doctor first.");
        }
        return changeActive(id, true);
    }

    private List<String> changeActive(String id, boolean newValue) {
        Optional<Doctor> found = findById(id);
        if (found.isEmpty()) {
            return List.of("Doctor not found.");
        }
        Doctor doctor = found.get();
        if (doctor.isActive() == newValue) {
            return List.of(newValue ? "Doctor is already active." : "Doctor is already inactive.");
        }

        doctor.setActive(newValue);
        try {
            FileHandler.save(fileName, doctors);
        } catch (StorageException e) {
            doctor.setActive(!newValue);   // undo
            return List.of("Could not save the change. The doctor was not modified. Please try again.");
        }
        return List.of();
    }

    // ---------- lookups ----------
    public synchronized Optional<Doctor> findById(String id) {
        if (id == null) {
            return Optional.empty();
        }
        for (Doctor d : doctors) {
            if (d.getId().equalsIgnoreCase(id.trim())) {
                return Optional.of(d);
            }
        }
        return Optional.empty();
    }

    public synchronized List<Doctor> getAll() {
        return new ArrayList<>(doctors);
    }

    public synchronized List<Doctor> getByDepartment(String departmentId) {
        List<Doctor> result = new ArrayList<>();
        for (Doctor d : doctors) {
            if (d.getDepartmentId().equals(departmentId)) {
                result.add(d);
            }
        }
        return result;
    }

    public synchronized boolean hasActiveDoctors(String departmentId) {
        for (Doctor d : doctors) {
            if (d.isActive() && d.getDepartmentId().equals(departmentId)) {
                return true;
            }
        }
        return false;
    }

    // ---------- helpers ----------
    // null = fine. A blank id is reported by Doctor.validate / setDepartmentId instead.
    private String departmentError(String departmentId) {
        if (departmentId == null || departmentId.isBlank()) {
            return null;
        }
        Optional<Department> found = departments.findById(departmentId);
        if (found.isEmpty()) {
            return "The selected department does not exist.";
        }
        if (!found.get().isActive()) {
            return "The selected department is inactive.";
        }
        return null;
    }

    // Old values were valid, so these setters always succeed
    private void restore(Doctor d, String name, String specialty, String departmentId,
                         WorkingSchedule schedule, double fee) {
        d.setName(name);
        d.setSpecialty(specialty);
        d.setDepartmentId(departmentId);
        d.setWorkingSchedule(schedule);
        d.setConsultationFee(fee);
    }
}
