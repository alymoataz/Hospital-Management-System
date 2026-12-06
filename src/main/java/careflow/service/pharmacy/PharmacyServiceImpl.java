package careflow.service.pharmacy;

import careflow.model.Medication;
import careflow.model.Prescription;
import careflow.model.PrescriptionItem;
import careflow.model.billing.Invoice;
import careflow.model.billing.InvoiceItem;
import careflow.service.billing.InvoiceCreator;
import careflow.storage.Repository;
import careflow.storage.StorageException;
import careflow.util.Result;

import java.math.BigDecimal;
import java.util.*;

// Business logic of Module 6 (prescriptions and pharmacy).
// It implements two small interfaces, one per role (Interface Segregation).
// It depends only on what it receives in the constructor (Dependency Inversion): the repositories
// and InvoiceCreator. It does not know BillingServiceImpl, so billing can change without touching it.
// Methods are synchronized so two overlapping operations cannot both take the same stock.
public class PharmacyServiceImpl implements PharmacyService, PrescriptionService {

    private static final String PRESCRIPTION_PREFIX = "RX-";
    private static final String MEDICATION_PREFIX = "MED-";

    private final Repository<Medication> medications;
    private final Repository<Prescription> prescriptions;
    private final InvoiceCreator invoiceCreator;

    public PharmacyServiceImpl(Repository<Medication> medications, Repository<Prescription> prescriptions,
                               InvoiceCreator invoiceCreator) {
        this.medications = medications;
        this.prescriptions = prescriptions;
        this.invoiceCreator = invoiceCreator;
    }

    // ===== PrescriptionService: used by the doctor (P3) =====

    @Override
    public synchronized List<Medication> getMedicationCatalog() {
        return medications.findAll();
    }

    @Override
    public synchronized Result<Prescription> createPrescription(String patientId, String patientName,
                                                                String doctorName, List<PrescriptionItem> items) {
        // Scenario 2: invalid data received from another module.
        if (patientId == null || patientId.isBlank()) {
            return Result.fail("The prescription has no patient.");
        }
        if (items == null || items.isEmpty()) {
            return Result.fail("Add at least one medication to the prescription.");
        }
        for (PrescriptionItem item : items) {
            if (medications.findById(item.getMedicationId()).isEmpty()) {
                return Result.fail(item.getMedicationName() + " is not in the pharmacy catalog.");
            }
        }
        Prescription prescription = new Prescription(prescriptions.nextId(PRESCRIPTION_PREFIX), patientId,
                patientName, doctorName, items);
        return prescriptions.saveChange(Result.ok(prescription,
                "Prescription " + prescription.getId() + " was sent to the pharmacy."));
    }

    @Override
    public synchronized List<Prescription> getPrescriptionsForPatient(String patientId) {
        return prescriptions.findWhere(prescription -> prescription.getPatientId().equals(patientId));
    }

    // ===== PharmacyService: used by the pharmacist =====

    @Override
    public synchronized List<Prescription> getPendingPrescriptions() {
        return prescriptions.findWhere(Prescription::isPending);
    }

    // Hands over the medication and bills the patient for exactly what was given.
    // Everything is checked on copies first; nothing real changes unless every step works.
    // Scenario 2 (an operation fails after some processing): if saving or billing fails,
    // the originals are put back, so stock and prescription stay as they were.
    @Override
    public synchronized Result<Prescription> dispense(String prescriptionId, List<Integer> quantities) {
        Optional<Prescription> found = prescriptions.findById(prescriptionId);
        if (found.isEmpty()) {
            return Result.fail("Prescription " + prescriptionId + " was not found.");
        }
        Prescription original = found.get();

        // 1. Record the quantities on a copy (the prescription checks its own rules).
        Prescription prescription = original.copy();
        Result<Prescription> recorded = prescription.recordDispense(quantities);
        if (!recorded.isSuccess()) {
            return recorded;
        }

        // 2. Take the units out of copies of the medications and prepare the invoice lines.
        Map<String, Medication> originalMedications = new LinkedHashMap<>();
        Map<String, Medication> changedMedications = new LinkedHashMap<>();
        List<InvoiceItem> charges = new ArrayList<>();
        for (PrescriptionItem item : prescription.getItems()) {
            int quantity = item.getDispensedQuantity();
            if (quantity == 0) {
                continue;
            }
            String medicationId = item.getMedicationId();
            if (!changedMedications.containsKey(medicationId)) {
                Optional<Medication> stored = medications.findById(medicationId);
                if (stored.isEmpty()) {
                    return Result.fail(item.getMedicationName() + " is not in the pharmacy inventory.");
                }
                originalMedications.put(medicationId, stored.get());
                changedMedications.put(medicationId, stored.get().copy());
            }
            // The same copy is reused if a medication appears twice, so the stock check adds up.
            Medication medication = changedMedications.get(medicationId);
            Result<Medication> taken = medication.removeStock(quantity);  // Scenario 1 checks
            if (!taken.isSuccess()) {
                return Result.fail(taken.getMessage());
            }
            charges.add(new InvoiceItem(medication.getName(), quantity, medication.getUnitPrice()));
        }

        // 3. Put the copies in place and save. If saving fails, put the originals back.
        prescriptions.put(prescription);
        changedMedications.values().forEach(medications::put);
        Optional<String> saveError = saveAll();
        if (saveError.isPresent()) {
            undo(original, originalMedications.values());
            return Result.fail(saveError.get());
        }

        // 4. Bill the patient. If the invoice fails, the dispense is undone too.
        Result<Invoice> invoice = invoiceCreator.createInvoice(prescription.getPatientId(),
                prescription.getPatientName(), "Prescription " + prescription.getId(), charges);
        if (!invoice.isSuccess()) {
            undo(original, originalMedications.values());
            return Result.fail("Dispensing was cancelled because the invoice failed. " + invoice.getMessage());
        }
        return Result.ok(prescription, recorded.getMessage() + " Invoice " + invoice.getValue().getId()
                + " was created.");
    }

    @Override
    public synchronized Result<Prescription> reject(String prescriptionId, String reason) {
        Optional<Prescription> found = prescriptions.findById(prescriptionId);
        if (found.isEmpty()) {
            return Result.fail("Prescription " + prescriptionId + " was not found.");
        }
        return prescriptions.saveChange(found.get().copy().reject(reason));
    }

    @Override
    public synchronized List<Medication> getInventory() {
        return medications.findAll();
    }

    @Override
    public synchronized List<Medication> getLowStockMedications() {
        return medications.findWhere(Medication::isLowStock);
    }

    @Override
    public synchronized Result<Medication> addMedication(String name, BigDecimal unitPrice, int stock,
                                                         int reorderLevel) {
        if (name == null || name.isBlank()) {
            return Result.fail("Enter the medication name.");
        }
        if (unitPrice == null || unitPrice.signum() < 0) {
            return Result.fail("The price cannot be negative.");
        }
        if (stock < 0 || reorderLevel < 0) {
            return Result.fail("Stock and reorder level cannot be negative.");
        }
        String cleanName = name.trim();
        if (!medications.findWhere(m -> m.getName().equalsIgnoreCase(cleanName)).isEmpty()) {
            return Result.fail(cleanName + " is already in the inventory. Use \"Add stock\" instead.");
        }
        Medication medication = new Medication(medications.nextId(MEDICATION_PREFIX), cleanName, unitPrice,
                stock, reorderLevel);
        return medications.saveChange(Result.ok(medication, cleanName + " was added to the inventory."));
    }

    @Override
    public synchronized Result<Medication> addStock(String medicationId, int quantity) {
        Optional<Medication> found = medications.findById(medicationId);
        if (found.isEmpty()) {
            return Result.fail("Medication " + medicationId + " was not found.");
        }
        return medications.saveChange(found.get().copy().addStock(quantity));
    }

    // Saves both pharmacy files. Returns the error message if something failed.
    private Optional<String> saveAll() {
        try {
            medications.save();
            prescriptions.save();
            return Optional.empty();
        } catch (StorageException e) {
            return Optional.of("Could not save, so nothing was changed. " + e.getMessage());
        }
    }

    // Puts the untouched originals back and saves again, so the files match memory.
    private void undo(Prescription original, Collection<Medication> originalMedications) {
        prescriptions.put(original);
        originalMedications.forEach(medications::put);
        saveAll();  // best effort: the user already gets the error message
    }
}
