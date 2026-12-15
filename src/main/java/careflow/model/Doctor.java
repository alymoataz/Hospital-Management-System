package careflow.model;

import java.util.ArrayList;
import java.util.List;

public class Doctor implements Identifiable {
    private String id;
    private String name;
    private String specialty;
    private String departmentId;
    private WorkingSchedule workingSchedule;
    private double consultationFee;
    private boolean active;

    // The service must call validate(...) first
    public Doctor(String id, String name, String specialty, String departmentId,
                  WorkingSchedule workingSchedule, double consultationFee) {
        this.id = id;
        this.name = name.trim();
        this.specialty = specialty.trim();
        this.departmentId = departmentId;
        this.workingSchedule = workingSchedule;
        this.consultationFee = consultationFee;
        this.active = true;
    }
    @Override
    public String getId() {
        return id;
    }
    @Override
    public void setId(String id) {
        this.id = id;
    }
    public String getName() {
        return name;
    }
    public String getSpecialty() {
        return specialty;
    }
    public String getDepartmentId() {
        return departmentId;
    }
    public WorkingSchedule getWorkingSchedule() {
        return workingSchedule;
    }
    public double getConsultationFee() {
        return consultationFee;
    }
    public boolean isActive() {
        return active;
    }

    // ---------- shared validation rules ----------
    // Each returns an error message, or null if the value is fine.
    private static String nameError(String name) {
        if (name == null || name.isBlank()) {
            return "Doctor name is required.";
        }
        return null;
    }

    private static String specialtyError(String specialty) {
        if (specialty == null || specialty.isBlank()) {
            return "Specialty is required.";
        }
        return null;
    }

    private static String departmentError(String departmentId) {
        if (departmentId == null || departmentId.isBlank()) {
            return "A department is required.";
        }
        return null;
    }

    private static String scheduleError(WorkingSchedule schedule) {
        if (schedule == null) {
            return "A working schedule is required.";
        }
        return null;
    }

    private static String feeError(double fee) {
        if (Double.isNaN(fee) || Double.isInfinite(fee) || fee <= 0) {
            return "Consultation fee must be greater than 0.";
        }
        return null;
    }

    // For creating a doctor: returns every problem. Empty list = valid.
    public static List<String> validate(String name, String specialty, String departmentId,
                                        WorkingSchedule schedule, double fee) {
        List<String> errors = new ArrayList<>();
        String[] results = {
            nameError(name),
            specialtyError(specialty),
            departmentError(departmentId),
            scheduleError(schedule),
            feeError(fee)
        };
        for (String r : results) {
            if (r != null) {
                errors.add(r);
            }
        }
        return errors;
    }

    // Empty list = change applied. Non-empty = nothing changed.
    public List<String> setName(String name) {
        String error = nameError(name);
        if (error != null) {
            return List.of(error);
        }
        this.name = name.trim();
        return List.of();
    }

    public List<String> setSpecialty(String specialty) {
        String error = specialtyError(specialty);
        if (error != null) {
            return List.of(error);
        }
        this.specialty = specialty.trim();
        return List.of();
    }

    // Only checks the id isn't blank. DoctorService must check the department exists and is active.
    public List<String> setDepartmentId(String departmentId) {
        String error = departmentError(departmentId);
        if (error != null) {
            return List.of(error);
        }
        this.departmentId = departmentId;
        return List.of();
    }

    public List<String> setWorkingSchedule(WorkingSchedule workingSchedule) {
        String error = scheduleError(workingSchedule);
        if (error != null) {
            return List.of(error);
        }
        this.workingSchedule = workingSchedule;
        return List.of();
    }

    public List<String> setConsultationFee(double consultationFee) {
        String error = feeError(consultationFee);
        if (error != null) {
            return List.of(error);
        }
        this.consultationFee = consultationFee;
        return List.of();
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
