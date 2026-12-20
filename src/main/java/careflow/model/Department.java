package careflow.model;

import java.util.List;

public class Department implements Identifiable {
    private String id;
    private String name;
    private boolean active;

    // The service must call nameError(...) before creating a Department
    public Department(String id, String name) {
        this.id = id;
        this.name = name.trim();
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
    public boolean isActive() {
        return active;
    }
    // Returns an error message, or null if the name is fine
    public static String nameError(String name) {
        if (name == null || name.isBlank()) {
            return "Department name is required.";
        }
        return null;
    }
    // Empty list = renamed. Non-empty = nothing changed.
    public List<String> setName(String name) {
        String error = nameError(name);
        if (error != null) {
            return List.of(error);
        }
        this.name = name.trim();
        return List.of();
    }
    public void setActive(boolean active) {
        this.active = active;
    }
}
