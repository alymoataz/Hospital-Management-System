package careflow.service;

import careflow.model.Consultation;
import careflow.model.Prescription;
import careflow.model.PrescriptionItem;
import careflow.model.pharmacy.PharmacyPrescription;
import careflow.service.billing.VisitInvoiceListener;
import careflow.service.pharmacy.PharmacyService;
import careflow.storage.FileHandler;
import careflow.util.StorageException;
import careflow.util.VisitFinishedEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

// Adapter pattern (structural): the two handoffs from Person 3 to Person 4, with no change to Person 3's code.
// It reads the consultations that Person 3's ConsultationService already saves, and for every finished visit:
//   1. bills the visit, by giving VisitInvoiceListener the same VisitFinishedEvent that Person 3 announces;
//   2. turns the visit's Prescription into the pharmacy's PharmacyPrescription and sends it to the pharmacy.
// Each visit and each prescription is handled only once, however often this runs.
public class PharmacyBillingHandoff {

    // The name ConsultationService saves its consultations under (consultations.ser).
    public static final String CONSULTATIONS_FILE = "consultations";

    private final Supplier<List<Consultation>> consultations;
    private final PharmacyService pharmacy;
    private final VisitInvoiceListener visitBilling;

    public PharmacyBillingHandoff(Supplier<List<Consultation>> consultations, PharmacyService pharmacy,
                                  VisitInvoiceListener visitBilling) {
        this.consultations = Objects.requireNonNull(consultations);
        this.pharmacy = Objects.requireNonNull(pharmacy);
        this.visitBilling = Objects.requireNonNull(visitBilling);
    }

    // Reads the consultations from the file ConsultationService saves, through the team's FileHandler.
    public static PharmacyBillingHandoff fromSavedConsultations(PharmacyService pharmacy, VisitInvoiceListener visitBilling) {
        return new PharmacyBillingHandoff(() -> FileHandler.<Consultation>load(CONSULTATIONS_FILE), pharmacy, visitBilling);
    }

    // Brings in every finished visit that isn't handled yet.
    // Returns what went wrong (an empty list means everything was brought in). It never crashes the screen.
    public List<String> importFinishedVisits() {
        List<String> problems = new ArrayList<>();
        List<Consultation> saved;
        try {
            saved = consultations.get();
        } catch (StorageException e) {
            problems.add("The finished visits could not be read: " + e.getMessage());
            return problems;
        }

        for (Consultation consultation : saved) {
            // Only finished visits: before that, the doctor may still be adding medicines.
            if (consultation == null || !consultation.isFinished()) {
                continue;
            }
            String visitId = consultation.getConsultationId();
            try {
                visitBilling.onVisitFinished(new VisitFinishedEvent(
                        visitId, consultation.getPatientId(), consultation.getDoctorId()));
            } catch (RuntimeException e) {
                problems.add("Visit " + visitId + " was not billed: " + e.getMessage());
            }

            Prescription prescription = consultation.getPrescription();
            if (prescription == null || prescription.getItems().isEmpty() || pharmacy.hasPrescription(prescription.getId())) {
                continue;
            }
            try {
                pharmacy.receivePrescription(toPharmacyPrescription(visitId, prescription));
            } catch (RuntimeException e) {
                problems.add("Prescription " + prescription.getId() + " was not sent to the pharmacy: " + e.getMessage());
            }
        }
        return problems;
    }

    // Person 3's Prescription -> the pharmacy's PharmacyPrescription (built with its Builder).
    static PharmacyPrescription toPharmacyPrescription(String visitId, Prescription prescription) {
        PharmacyPrescription.Builder builder = new PharmacyPrescription.Builder(
                prescription.getId(), prescription.getPatientId(), prescription.getDoctorId())
                .visitId(visitId);
        for (PrescriptionItem item : prescription.getItems()) {
            builder.addItem(item.getMedicationId(), item.getQuantity(), instructionsOf(item));
        }
        return builder.build();
    }

    // For example "500mg, 3 times a day, 5 days, after meals": the parts the doctor filled in.
    private static String instructionsOf(PrescriptionItem item) {
        List<String> parts = new ArrayList<>();
        for (String part : new String[]{item.getDosage(), item.getFrequency(), item.getDuration(), item.getInstructions()}) {
            if (part != null && !part.isBlank()) {
                parts.add(part.trim());
            }
        }
        return String.join(", ", parts);
    }
}