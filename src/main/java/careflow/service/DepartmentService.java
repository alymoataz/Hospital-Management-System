package careflow.service;

import careflow.model.Department;
import careflow.storage.FileHandler;
import careflow.util.StorageException;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class DepartmentService {
    private final String fileName;
    private final ArrayList<Department> departments;

    public DepartmentService() {
        this("departments");
    }

    public DepartmentService(String fileName) {
        this.fileName = fileName;
        this.departments = FileHandler.load(fileName);
        if (departments.isEmpty()) {
            seedSampleDepartments();
        }
    }

    // First run only: the sample departments are saved as data, not hardcoded in logic
    private void seedSampleDepartments() {
        String[] names = {"Cardiology", "Pediatrics", "Dermatology", "Neurology",
                          "Orthopedics", "General Medicine", "Dentistry"};
        for (String name : names) {
            departments.add(new Department(FileHandler.nextId("D", departments), name));
        }
        try {
            FileHandler.save(fileName, departments);
        } catch (StorageException e) {
            // stay in memory; the next successful save will write them
        }
    }

    // ---------- add ----------
    public synchronized List<String> add(String name) {
        String error = Department.nameError(name);
        if (error != null) {
            return List.of(error);
        }
        if (nameExists(name, null)) {
            return List.of("A department with this name already exists.");
        }

        Department department = new Department(FileHandler.nextId("D", departments), name);
        departments.add(department);
        try {
            FileHandler.save(fileName, departments);
        } catch (StorageException e) {
            departments.remove(department);
            return List.of("Could not save the department. No changes were made. Please try again.");
        }
        return List.of();
    }

    // ---------- rename ----------
    public synchronized List<String> rename(String id, String newName) {
        Optional<Department> found = findById(id);
        if (found.isEmpty()) {
            return List.of("Department not found.");
        }
        Department department = found.get();

        String error = Department.nameError(newName);
        if (error != null) {
            return List.of(error);
        }
        if (nameExists(newName, department.getId())) {
            return List.of("A department with this name already exists.");
        }

        String oldName = department.getName();
        department.setName(newName);
        try {
            FileHandler.save(fileName, departments);
        } catch (StorageException e) {
            department.setName(oldName);   // undo
            return List.of("Could not save the change. The department was not modified. Please try again.");
        }
        return List.of();
    }

    // ---------- deactivate / reactivate ----------
    // Refuses if active doctors still belong to this department
    public synchronized List<String> deactivate(String id, DoctorService doctors) {
        if (doctors.hasActiveDoctors(id)) {
            return List.of("This department still has active doctors. Deactivate or move them first.");
        }
        return changeActive(id, false);
    }

    public synchronized List<String> reactivate(String id) {
        return changeActive(id, true);
    }

    private List<String> changeActive(String id, boolean newValue) {
        Optional<Department> found = findById(id);
        if (found.isEmpty()) {
            return List.of("Department not found.");
        }
        Department department = found.get();
        if (department.isActive() == newValue) {
            return List.of(newValue ? "Department is already active." : "Department is already inactive.");
        }

        department.setActive(newValue);
        try {
            FileHandler.save(fileName, departments);
        } catch (StorageException e) {
            department.setActive(!newValue);   // undo
            return List.of("Could not save the change. The department was not modified. Please try again.");
        }
        return List.of();
    }

    // ---------- lookups ----------
    public synchronized Optional<Department> findById(String id) {
        if (id == null) {
            return Optional.empty();
        }
        for (Department d : departments) {
            if (d.getId().equalsIgnoreCase(id.trim())) {
                return Optional.of(d);
            }
        }
        return Optional.empty();
    }

    public synchronized List<Department> getAll() {
        return new ArrayList<>(departments);
    }

    // For dropdowns: only departments you can still add doctors to
    public synchronized List<Department> getActive() {
        List<Department> result = new ArrayList<>();
        for (Department d : departments) {
            if (d.isActive()) {
                result.add(d);
            }
        }
        return result;
    }

    // ---------- helpers ----------
    private boolean nameExists(String name, String excludeId) {
        String wanted = normalize(name);
        for (Department d : departments) {
            if (excludeId != null && d.getId().equals(excludeId)) {
                continue;
            }
            if (normalize(d.getName()).equals(wanted)) {
                return true;
            }
        }
        return false;
    }

    private static String normalize(String name) {
        return name.trim().replaceAll("\\s+", " ").toLowerCase();
    }
}
