package careflow.service;

import careflow.model.Patient;
import careflow.storage.FileHandler;
import careflow.util.StorageException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PatientService {
    private final String fileName;
    private final ArrayList<Patient> patients;

    public PatientService() {
        this("patients");
    }

    // A separate file name lets tests use "test_patients" instead of the real data
    public PatientService(String fileName) {
        this.fileName = fileName;
        this.patients = FileHandler.load(fileName);
    }

    // ---------- register ----------
    // Returns error messages. Empty list = the patient was registered.
    public synchronized List<String> register(String name, String phone, LocalDate dob,
                                              String address, String emergencyContact) {
        // 1. peek at the next id (the list doesn't change, so nothing is "used up")
        String id = FileHandler.nextId("P", patients);

        // 2. create the Builder with the required fields, then the optional ones
        Patient.Builder builder = new Patient.Builder(id, name, phone, dob)
                .address(blankToNull(address))
                .emergencyContact(blankToNull(emergencyContact));

        // 3. validate; stop here if anything is wrong
        List<String> errors = builder.validate();
        if (!errors.isEmpty()) {
            return errors;
        }

        // 4. duplicate check (same name + date of birth)
        if (isDuplicate(name, dob, null)) {
            return List.of("A patient with the same name and date of birth already exists.");
        }

        // 5. build the patient and add it to the list
        Patient patient = builder.build();
        patients.add(patient);

        // 6. save; if it fails, undo the change so memory matches the file
        try {
            FileHandler.save(fileName, patients);
        } catch (StorageException e) {
            patients.remove(patient);
            return List.of("Could not save the patient. No changes were made. Please try again.");
        }

        // 7. success
        return List.of();
    }

    // ---------- lookups ----------
    public synchronized Optional<Patient> findById(String id) {
        if (id == null) {
            return Optional.empty();
        }
        for (Patient p : patients) {
            if (p.getId().equalsIgnoreCase(id.trim())) {
                return Optional.of(p);
            }
        }
        return Optional.empty();
    }

    // A copy, so a screen can't accidentally change the service's own list
    public synchronized List<Patient> getAll() {
        return new ArrayList<>(patients);
    }

    // Matches the text against id, name, or phone (case-insensitive, partial match).
    // An empty search returns everyone.
    public synchronized List<Patient> search(String query) {
        List<Patient> results = new ArrayList<>();
        if (query == null || query.isBlank()) {
            results.addAll(patients);
            return results;
        }
        String q = query.trim().toLowerCase();
        for (Patient p : patients) {
            if (p.getId().toLowerCase().contains(q)
                    || p.getName().toLowerCase().contains(q)
                    || p.getPhoneNumber().contains(q)) {
                results.add(p);
            }
        }
        return results;
    }

    // ---------- edit ----------
    // Returns error messages. Empty list = the patient was updated.
    public synchronized List<String> edit(String id, String name, String phone, LocalDate dob,
                                          String address, String emergencyContact) {
        Optional<Patient> found = findById(id);
        if (found.isEmpty()) {
            return List.of("Patient not found.");
        }
        Patient patient = found.get();

        // remember the old values so we can undo
        String oldName = patient.getName();
        String oldPhone = patient.getPhoneNumber();
        LocalDate oldDob = patient.getDateOfBirth();
        String oldAddress = patient.getAddress();
        String oldEmergency = patient.getEmergencyContact();

        // apply the new values; each setter validates and returns its errors
        List<String> errors = new ArrayList<>();
        errors.addAll(patient.setName(name));
        errors.addAll(patient.setPhoneNumber(phone));
        errors.addAll(patient.setDateOfBirth(dob));
        patient.setAddress(blankToNull(address));
        patient.setEmergencyContact(blankToNull(emergencyContact));

        // the edit must not make this patient a duplicate of someone else
        if (errors.isEmpty() && isDuplicate(patient.getName(), patient.getDateOfBirth(), patient.getId())) {
            errors.add("Another patient with the same name and date of birth already exists.");
        }

        if (!errors.isEmpty()) {
            restore(patient, oldName, oldPhone, oldDob, oldAddress, oldEmergency);
            return errors;
        }

        try {
            FileHandler.save(fileName, patients);
        } catch (StorageException e) {
            restore(patient, oldName, oldPhone, oldDob, oldAddress, oldEmergency);
            return List.of("Could not save the changes. The patient was not modified. Please try again.");
        }
        return List.of();
    }

    // ---------- deactivate / reactivate ----------
    public synchronized List<String> deactivate(String id) {
        return changeActive(id, false);
    }

    public synchronized List<String> reactivate(String id) {
        return changeActive(id, true);
    }

    private List<String> changeActive(String id, boolean newValue) {
        Optional<Patient> found = findById(id);
        if (found.isEmpty()) {
            return List.of("Patient not found.");
        }
        Patient patient = found.get();
        if (patient.isActive() == newValue) {
            return List.of(newValue ? "Patient is already active." : "Patient is already inactive.");
        }

        patient.setActive(newValue);
        try {
            FileHandler.save(fileName, patients);
        } catch (StorageException e) {
            patient.setActive(!newValue);   // undo
            return List.of("Could not save the change. The patient was not modified. Please try again.");
        }
        return List.of();
    }

    // ---------- helpers ----------
    // excludeId lets edit() ignore the patient being edited (pass null when registering).
    // Inactive patients count too: better to reactivate than to create a second record.
    private boolean isDuplicate(String name, LocalDate dob, String excludeId) {
        String wanted = normalize(name);
        for (Patient p : patients) {
            if (excludeId != null && p.getId().equals(excludeId)) {
                continue;
            }
            if (normalize(p.getName()).equals(wanted) && p.getDateOfBirth().equals(dob)) {
                return true;
            }
        }
        return false;
    }

    // Old values were valid, so these setters always succeed
    private void restore(Patient p, String name, String phone, LocalDate dob,
                         String address, String emergency) {
        p.setName(name);
        p.setPhoneNumber(phone);
        p.setDateOfBirth(dob);
        p.setAddress(address);
        p.setEmergencyContact(emergency);
    }

    //converts name into a trimmed version and lowercase
    private static String normalize(String name) {
        return name.trim().replaceAll("\\s+", " ").toLowerCase();
    }

    // The form sends "" for an empty optional field; store null instead
    private static String blankToNull(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        return text.trim();
    }
}
