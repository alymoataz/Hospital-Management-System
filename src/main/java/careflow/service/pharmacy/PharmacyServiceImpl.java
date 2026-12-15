package careflow.service.pharmacy;

import careflow.model.billing.InvoiceItem;
import careflow.model.pharmacy.Medication;
import careflow.model.pharmacy.PharmacyException;
import careflow.model.pharmacy.PharmacyPrescription;
import careflow.model.pharmacy.PharmacyPrescriptionItem;
import careflow.model.pharmacy.StockCheck;
import careflow.service.billing.InvoiceCreator;
import careflow.storage.PharmacyBillingFileStore;
import careflow.storage.PharmacyBillingStore;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

// Pharmacy (Module 6): pending prescriptions, stock check, dispense (all or what is available),
// reject, and the medication inventory. Dispensing also bills the patient through billing.
public class PharmacyServiceImpl implements PharmacyService {

    // Where the pharmacy saves its data when the app runs. No other module uses these file names.
    public static final Path DEFAULT_MEDICATIONS_FILE = Path.of("data", "pharmacy_medications.ser");
    public static final Path DEFAULT_PRESCRIPTIONS_FILE = Path.of("data", "pharmacy_prescriptions.ser");

    private static final String ID_PREFIX = "MED-";

    private final PharmacyBillingStore<Medication> medicationStore;
    private final PharmacyBillingStore<PharmacyPrescription> prescriptionStore;
    private final InvoiceCreator billing;
    private List<Medication> medications;
    private List<PharmacyPrescription> prescriptions;

    // Loads the saved data. Throws PharmacyException with a clear message if a file can't be read.
    public PharmacyServiceImpl(PharmacyBillingStore<Medication> medicationStore,
                               PharmacyBillingStore<PharmacyPrescription> prescriptionStore,
                               InvoiceCreator billing) {
        this.medicationStore = Objects.requireNonNull(medicationStore);
        this.prescriptionStore = Objects.requireNonNull(prescriptionStore);
        this.billing = Objects.requireNonNull(billing);
        try {
            this.medications = new ArrayList<>(medicationStore.loadAll());
            this.prescriptions = new ArrayList<>(prescriptionStore.loadAll());
        } catch (IOException e) {
            throw new PharmacyException("The pharmacy data could not be loaded: " + e.getMessage());
        }
    }

    // A ready-made service that saves to data/pharmacy_medications.ser and data/pharmacy_prescriptions.ser.
    public static PharmacyServiceImpl openDefault(InvoiceCreator billing) {
        return new PharmacyServiceImpl(new PharmacyBillingFileStore<>(DEFAULT_MEDICATIONS_FILE),
                new PharmacyBillingFileStore<>(DEFAULT_PRESCRIPTIONS_FILE), billing);
    }

    // ---------------- Prescriptions ----------------

    // Handoff from Person 3: a doctor wrote this prescription during a consultation.
    @Override
    public void receivePrescription(PharmacyPrescription prescription) {
        if (prescription == null) {
            throw new PharmacyException("No prescription was given.");
        }
        if (findPrescriptionOrNull(prescription.getId()) != null) {
            throw new PharmacyException("Prescription " + prescription.getId() + " was already sent to the pharmacy.");
        }
        List<PharmacyPrescription> updated = new ArrayList<>(prescriptions);
        updated.add(prescription.copy());
        savePrescriptions(updated);
        prescriptions = updated;
    }

    @Override
    public List<PharmacyPrescription> getPendingPrescriptions() {
        List<PharmacyPrescription> result = new ArrayList<>();
        for (PharmacyPrescription prescription : prescriptions) {
            if (prescription.isPending()) {
                result.add(prescription.copy());
            }
        }
        return result;
    }

    @Override
    public List<PharmacyPrescription> getAllPrescriptions() {
        List<PharmacyPrescription> result = new ArrayList<>();
        for (PharmacyPrescription prescription : prescriptions) {
            result.add(prescription.copy());
        }
        return result;
    }

    @Override
    public List<StockCheck> checkStock(String prescriptionId) {
        return checkStock(findPrescription(prescriptionId));
    }

    // Scenario 1: refused when a medicine is unavailable or there is less stock than prescribed.
    @Override
    public PharmacyPrescription dispense(String prescriptionId) {
        PharmacyPrescription prescription = findPrescription(prescriptionId);
        prescription.checkPending();
        List<StockCheck> checks = checkStock(prescription);
        List<String> problems = new ArrayList<>();
        for (StockCheck check : checks) {
            if (!check.isAvailable()) {
                problems.add(check.describeProblem());
            }
        }
        if (!problems.isEmpty()) {
            throw new PharmacyException("Prescription " + prescription.getId() + " can't be dispensed in full: "
                    + String.join("; ", problems) + ". Dispense what is available, or reject it.");
        }
        return giveOut(prescription, checks);
    }

    // Partial dispensing: gives what is in stock now.
    @Override
    public PharmacyPrescription dispenseAvailable(String prescriptionId) {
        PharmacyPrescription prescription = findPrescription(prescriptionId);
        prescription.checkPending();
        List<StockCheck> checks = checkStock(prescription);
        boolean anythingToGive = false;
        for (StockCheck check : checks) {
            if (check.getCanDispense() > 0) {
                anythingToGive = true;
            }
        }
        if (!anythingToGive) {
            throw new PharmacyException("None of the medicines on prescription " + prescription.getId()
                    + " are in stock. Reject it instead.");
        }
        return giveOut(prescription, checks);
    }

    @Override
    public PharmacyPrescription reject(String prescriptionId, String reason) {
        PharmacyPrescription original = findPrescription(prescriptionId);
        PharmacyPrescription changed = original.copy();
        changed.reject(reason);
        List<PharmacyPrescription> updated = replace(prescriptions, original, changed);
        savePrescriptions(updated);
        prescriptions = updated;
        return changed.copy();
    }

    // ---------------- Inventory ----------------

    @Override
    public List<Medication> getInventory() {
        List<Medication> result = new ArrayList<>();
        for (Medication medication : medications) {
            result.add(medication.copy());
        }
        result.sort(Comparator.comparing(Medication::getName, String.CASE_INSENSITIVE_ORDER));
        return result;
    }

    @Override
    public List<Medication> getLowStockMedications() {
        List<Medication> result = new ArrayList<>();
        for (Medication medication : getInventory()) {
            if (medication.isLowStock()) {
                result.add(medication);
            }
        }
        return result;
    }

    @Override
    public Medication addMedication(String name, BigDecimal unitPrice, int stock, int reorderLevel) {
        if (findMedicationByName(name) != null) {
            throw new PharmacyException(name.trim() + " is already in the inventory. Use Restock to add units.");
        }
        Medication medication = new Medication(nextMedicationId(), name, unitPrice, stock, reorderLevel);
        List<Medication> updated = new ArrayList<>(medications);
        updated.add(medication);
        saveMedications(updated);
        medications = updated;
        return medication.copy();
    }

    @Override
    public Medication restock(String medicationId, int quantity) {
        Medication original = findMedication(medicationId, medications);
        Medication changed = original.copy();
        changed.addStock(quantity);
        List<Medication> updated = replace(medications, original, changed);
        saveMedications(updated);
        medications = updated;
        return changed.copy();
    }

    // ---------------- Helpers ----------------

    // Checks every medicine on the prescription against the stock.
    // Two lines with the same medicine share its stock, so the second line only gets what is left.
    private List<StockCheck> checkStock(PharmacyPrescription prescription) {
        Map<String, Integer> left = new HashMap<>();   // medication ID -> units not promised yet
        List<StockCheck> checks = new ArrayList<>();
        for (PharmacyPrescriptionItem item : prescription.getItems()) {
            Medication medication = findMedicationByName(item.getMedicationName());
            int canDispense = 0;
            if (medication != null) {
                int available = left.getOrDefault(medication.getId(), medication.getStock());
                canDispense = Math.min(available, item.getQuantity());
                left.put(medication.getId(), available - canDispense);
            }
            checks.add(new StockCheck(item, medication == null ? null : medication.copy(), canDispense));
        }
        return checks;
    }

    // Takes the medicines out of stock, marks the prescription and bills the patient.
    // It works on copies first; if any step fails, everything is put back (undone).
    private PharmacyPrescription giveOut(PharmacyPrescription original, List<StockCheck> checks) {
        List<Medication> newMedications = new ArrayList<>();
        for (Medication medication : medications) {
            newMedications.add(medication.copy());
        }
        List<Integer> given = new ArrayList<>();
        List<InvoiceItem> charges = new ArrayList<>();
        for (StockCheck check : checks) {
            int quantity = check.getCanDispense();
            given.add(quantity);
            if (quantity > 0) {
                Medication medication = findMedication(check.getMedication().getId(), newMedications);
                medication.removeStock(quantity);
                charges.add(new InvoiceItem(medication.getName(), quantity, medication.getUnitPrice()));
            }
        }
        PharmacyPrescription changed = original.copy();
        changed.recordDispense(given);
        List<PharmacyPrescription> newPrescriptions = replace(prescriptions, original, changed);

        List<Medication> oldMedications = medications;
        List<PharmacyPrescription> oldPrescriptions = prescriptions;

        // 1. Save the new stock and the dispensed prescription.
        saveMedications(newMedications);
        try {
            savePrescriptions(newPrescriptions);
        } catch (PharmacyException e) {
            undo(oldMedications, oldPrescriptions);
            throw e;
        }
        medications = newMedications;
        prescriptions = newPrescriptions;

        // 2. Bill the patient for what was given (handoff to billing).
        try {
            billing.createInvoice(changed.getPatientId(), "Pharmacy (prescription " + changed.getId() + ")", charges);
        } catch (RuntimeException e) {
            undo(oldMedications, oldPrescriptions);
            throw new PharmacyException("Nothing was dispensed, because the invoice could not be created. " + e.getMessage());
        }
        return changed.copy();
    }

    // Puts the old stock and prescriptions back after a later step failed.
    private void undo(List<Medication> oldMedications, List<PharmacyPrescription> oldPrescriptions) {
        medications = oldMedications;
        prescriptions = oldPrescriptions;
        try {
            medicationStore.saveAll(oldMedications);
            prescriptionStore.saveAll(oldPrescriptions);
        } catch (IOException ignored) {
            // The data in memory is correct again. Each file is corrected the next time it is saved.
        }
    }

    private void saveMedications(List<Medication> updated) {
        try {
            medicationStore.saveAll(updated);
        } catch (IOException e) {
            throw new PharmacyException("The change was not saved, so it was undone. " + e.getMessage());
        }
    }

    private void savePrescriptions(List<PharmacyPrescription> updated) {
        try {
            prescriptionStore.saveAll(updated);
        } catch (IOException e) {
            throw new PharmacyException("The change was not saved, so it was undone. " + e.getMessage());
        }
    }

    private PharmacyPrescription findPrescription(String prescriptionId) {
        if (prescriptionId == null || prescriptionId.isBlank()) {
            throw new PharmacyException("Choose a prescription first.");
        }
        PharmacyPrescription prescription = findPrescriptionOrNull(prescriptionId);
        if (prescription == null) {
            throw new PharmacyException("Prescription " + prescriptionId.trim() + " was not found.");
        }
        return prescription;
    }

    private PharmacyPrescription findPrescriptionOrNull(String prescriptionId) {
        for (PharmacyPrescription prescription : prescriptions) {
            if (prescription.getId().equalsIgnoreCase(prescriptionId.trim())) {
                return prescription;
            }
        }
        return null;
    }

    private static Medication findMedication(String medicationId, List<Medication> list) {
        if (medicationId == null || medicationId.isBlank()) {
            throw new PharmacyException("Choose a medication first.");
        }
        for (Medication medication : list) {
            if (medication.getId().equalsIgnoreCase(medicationId.trim())) {
                return medication;
            }
        }
        throw new PharmacyException("Medication " + medicationId.trim() + " was not found.");
    }

    private Medication findMedicationByName(String name) {
        for (Medication medication : medications) {
            if (medication.hasName(name)) {
                return medication;
            }
        }
        return null;
    }

    // A new list where one element is swapped for its changed copy.
    private static <T> List<T> replace(List<T> list, T original, T changed) {
        List<T> updated = new ArrayList<>(list);
        updated.set(list.indexOf(original), changed);
        return updated;
    }

    // Next free number: MED-001, MED-002, ...
    private String nextMedicationId() {
        int highest = 0;
        for (Medication medication : medications) {
            try {
                highest = Math.max(highest, Integer.parseInt(medication.getId().substring(ID_PREFIX.length())));
            } catch (RuntimeException ignored) {
                // an ID in another format doesn't count
            }
        }
        return String.format(Locale.ROOT, "%s%03d", ID_PREFIX, highest + 1);
    }
}