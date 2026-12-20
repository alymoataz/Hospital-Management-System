package careflow.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Patient implements Identifiable {

    private String id;
    private String name;
    private String phoneNumber;
    private LocalDate dateOfBirth;
    private String address;           // optional, may be null
    private String emergencyContact;  // optional, may be null
    private boolean active;

    // Only the Builder can call this
    private Patient(Builder b) {
        this.id = b.id;
        this.name = b.name;
        this.phoneNumber = b.phoneNumber;
        this.dateOfBirth = b.dateOfBirth;
        this.address = b.address;
        this.emergencyContact = b.emergencyContact;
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

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public String getAddress() {
        return address;
    }

    public String getEmergencyContact() {
        return emergencyContact;
    }

    public boolean isActive() {
        return active;
    }

    // ---------- shared validation rules ----------
    // Each returns an error message, or null if the value is fine.
    // Used by both the Builder and the setters, so the rules live in one place.
    private static String nameError(String name) {
        if (name == null || name.isBlank()) {
            return "Name is required.";
        }
        return null;
    }

    private static String phoneError(String phone) {
        if (phone == null || !phone.matches("\\d{11}")) {
            return "Phone must be exactly 11 digits.";
        }
        return null;
    }

    private static String dobError(LocalDate dob) {
        if (dob == null) {
            return "Date of birth is required.";
        }
        if (dob.isAfter(LocalDate.now())) {
            return "Date of birth cannot be in the future.";
        }
        return null;
    }

    // ---------- setters ----------
    // Validated setters return a list of errors.
    // Empty list = the change was applied. Non-empty = nothing changed.
    public List<String> setName(String name) {
        String trimmed = (name == null) ? null : name.trim();
        String error = nameError(trimmed);
        if (error != null) {
            return List.of(error);
        }
        this.name = trimmed;
        return List.of();
    }

    public List<String> setPhoneNumber(String phoneNumber) {
        String trimmed = (phoneNumber == null) ? null : phoneNumber.trim();
        String error = phoneError(trimmed);
        if (error != null) {
            return List.of(error);
        }
        this.phoneNumber = trimmed;
        return List.of();
    }

    public List<String> setDateOfBirth(LocalDate dateOfBirth) {
        String error = dobError(dateOfBirth);
        if (error != null) {
            return List.of(error);
        }
        this.dateOfBirth = dateOfBirth;
        return List.of();
    }

    // Optional fields: nothing to validate
    public void setAddress(String address) {
        this.address = address;
    }

    public void setEmergencyContact(String emergencyContact) {
        this.emergencyContact = emergencyContact;
    }

    // Deactivate / reactivate (patients are never deleted)
    public void setActive(boolean active) {
        this.active = active;
    }

    // ---------- Builder ----------
    public static class Builder {
        // required
        private final String id;
        private final String name;
        private final String phoneNumber;
        private final LocalDate dateOfBirth;
        // optional
        private String address;
        private String emergencyContact;

        public Builder(String id, String name, String phoneNumber, LocalDate dateOfBirth) {
            this.id = id;
            this.name = (name == null) ? null : name.trim();
            this.phoneNumber = (phoneNumber == null) ? null : phoneNumber.trim();
            this.dateOfBirth = dateOfBirth;
        }

        public Builder address(String address) {
            this.address = address;
            return this;
        }

        public Builder emergencyContact(String emergencyContact) {
            this.emergencyContact = emergencyContact;
            return this;
        }

        // Returns every problem found. Empty list = valid.
        public List<String> validate() {
            List<String> errors = new ArrayList<>();

            if (id == null || id.isBlank()) {
                errors.add("Patient ID is required.");
            }

            String error = nameError(name);
            if (error != null) {
                errors.add(error);
            }

            error = phoneError(phoneNumber);
            if (error != null) {
                errors.add(error);
            }

            error = dobError(dateOfBirth);
            if (error != null) {
                errors.add(error);
            }

            return errors;
        }

        public Patient build() {
            if (!validate().isEmpty()) {
                throw new IllegalStateException("Call validate() first and fix the errors.");
            }
            return new Patient(this);
        }
    }
}
