package careflow.model.pharmacy;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

// The pharmacy's copy of a prescription that a doctor wrote during a consultation.
// Handoff: Person 3 builds it with PharmacyPrescription.Builder and sends it with
// PharmacyService.receivePrescription(...). The pharmacy then dispenses or rejects it.
// It has its own name, so it never clashes with Person 3's Prescription class.
public class PharmacyPrescription implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String id;
    private final String visitId;       // the consultation it came from (can be empty)
    private final String patientId;
    private final String doctorId;
    private final LocalDateTime receivedAt;
    private final List<PharmacyPrescriptionItem> items;
    private DispenseStatus status;
    private String rejectionReason;
    private LocalDateTime handledAt;    // when it was dispensed or rejected

    private PharmacyPrescription(Builder builder) {
        this.id = builder.id;
        this.visitId = builder.visitId;
        this.patientId = builder.patientId;
        this.doctorId = builder.doctorId;
        this.receivedAt = LocalDateTime.now();
        this.items = new ArrayList<>(builder.items);
        this.status = DispenseStatus.PENDING;
        this.rejectionReason = "";
    }

    // Used by copy().
    private PharmacyPrescription(PharmacyPrescription other) {
        this.id = other.id;
        this.visitId = other.visitId;
        this.patientId = other.patientId;
        this.doctorId = other.doctorId;
        this.receivedAt = other.receivedAt;
        this.items = new ArrayList<>();
        for (PharmacyPrescriptionItem item : other.items) {
            this.items.add(item.copy());
        }
        this.status = other.status;
        this.rejectionReason = other.rejectionReason;
        this.handledAt = other.handledAt;
    }

    // Records how many of each medicine the pharmacy gave, in the same order as getItems().
    // Everything given in full makes it DISPENSED, otherwise it is PARTIALLY_DISPENSED.
    public void recordDispense(List<Integer> givenQuantities) {
        checkPending();
        if (givenQuantities == null || givenQuantities.size() != items.size()) {
            throw new PharmacyException("Give one quantity for each medicine on the prescription.");
        }
        int totalGiven = 0;
        for (int i = 0; i < items.size(); i++) {
            Integer given = givenQuantities.get(i);
            PharmacyPrescriptionItem item = items.get(i);
            if (given == null || given < 0 || given > item.getQuantity()) {
                throw new PharmacyException("The quantity given for " + item.getMedicationName()
                        + " must be between 0 and " + item.getQuantity() + ".");
            }
            totalGiven += given;
        }
        if (totalGiven == 0) {
            throw new PharmacyException("Nothing was given. Reject the prescription instead.");
        }

        boolean complete = true;
        for (int i = 0; i < items.size(); i++) {
            int given = givenQuantities.get(i);
            items.get(i).setDispensedQuantity(given);
            if (given < items.get(i).getQuantity()) {
                complete = false;
            }
        }
        status = complete ? DispenseStatus.DISPENSED : DispenseStatus.PARTIALLY_DISPENSED;
        handledAt = LocalDateTime.now();
    }

    // The pharmacy won't fill this prescription, for example because nothing is in stock.
    public void reject(String reason) {
        checkPending();
        if (reason == null || reason.isBlank()) {
            throw new PharmacyException("Enter a reason for rejecting the prescription.");
        }
        status = DispenseStatus.REJECTED;
        rejectionReason = reason.trim();
        handledAt = LocalDateTime.now();
    }

    // A prescription can be dispensed or rejected only once.
    public void checkPending() {
        if (status != DispenseStatus.PENDING) {
            throw new PharmacyException("Prescription " + id + " is already " + status.toString().toLowerCase(Locale.ROOT) + ".");
        }
    }

    public boolean isPending() {
        return status == DispenseStatus.PENDING;
    }

    // A separate copy. Services change the copy and keep it only if saving works.
    public PharmacyPrescription copy() {
        return new PharmacyPrescription(this);
    }

    public String getId() {
        return id;
    }

    public String getVisitId() {
        return visitId;
    }

    public String getPatientId() {
        return patientId;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public LocalDateTime getReceivedAt() {
        return receivedAt;
    }

    public List<PharmacyPrescriptionItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public DispenseStatus getStatus() {
        return status;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public LocalDateTime getHandledAt() {
        return handledAt;
    }

    // Builder pattern (creational).
    // Builds a prescription one medicine at a time, so a prescription is never created half-filled:
    //   new PharmacyPrescription.Builder("RX-1", "P-1", "D-1")
    //       .visitId("V-1")
    //       .addItem("Paracetamol 500mg", 20, "1 tablet every 6 hours")
    //       .build();
    public static class Builder {

        private final String id;
        private final String patientId;
        private final String doctorId;
        private String visitId = "";
        private final List<PharmacyPrescriptionItem> items = new ArrayList<>();

        public Builder(String id, String patientId, String doctorId) {
            this.id = clean(id);
            this.patientId = clean(patientId);
            this.doctorId = clean(doctorId);
        }

        public Builder visitId(String visitId) {
            this.visitId = clean(visitId);
            return this;
        }

        public Builder addItem(String medicationName, int quantity, String instructions) {
            if (medicationName == null || medicationName.isBlank()) {
                throw new PharmacyException("Each medicine on the prescription needs a name.");
            }
            if (quantity < 1) {
                throw new PharmacyException("Quantity of " + medicationName.trim() + " must be at least 1.");
            }
            items.add(new PharmacyPrescriptionItem(medicationName.trim(), quantity, clean(instructions)));
            return this;
        }

        public Builder addItem(String medicationName, int quantity) {
            return addItem(medicationName, quantity, "");
        }

        public PharmacyPrescription build() {
            if (id.isEmpty()) {
                throw new PharmacyException("Prescription ID is missing.");
            }
            if (patientId.isEmpty()) {
                throw new PharmacyException("The prescription needs a patient ID.");
            }
            if (items.isEmpty()) {
                throw new PharmacyException("The prescription needs at least one medicine.");
            }
            return new PharmacyPrescription(this);
        }

        private static String clean(String text) {
            return text == null ? "" : text.trim();
        }
    }
}