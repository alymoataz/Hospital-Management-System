package careflow.model;

import careflow.util.Result;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

// A prescription written by the doctor during a consultation and handled by the pharmacy.
public class Prescription implements Identifiable, Serializable {

    // Version number for saved files.
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String patientId;
    private final String patientName;
    private final String doctorName;
    private final LocalDateTime createdAt;
    private final List<PrescriptionItem> items;
    private PrescriptionStatus status = PrescriptionStatus.PENDING;
    private String rejectionReason = "";

    public Prescription(String id, String patientId, String patientName, String doctorName,
                        List<PrescriptionItem> items) {
        this.id = Objects.requireNonNull(id);
        this.patientId = Objects.requireNonNull(patientId);
        this.patientName = Objects.requireNonNullElse(patientName, "");
        this.doctorName = Objects.requireNonNullElse(doctorName, "");
        this.createdAt = LocalDateTime.now();
        this.items = new ArrayList<>(items);
    }

    // Copy constructor used by copy(). Items are copied too, so the copy is fully independent.
    private Prescription(Prescription other) {
        this.id = other.id;
        this.patientId = other.patientId;
        this.patientName = other.patientName;
        this.doctorName = other.doctorName;
        this.createdAt = other.createdAt;
        this.items = new ArrayList<>();
        for (PrescriptionItem item : other.items) {
            this.items.add(item.copy());
        }
        this.status = other.status;
        this.rejectionReason = other.rejectionReason;
    }

    // Records what the pharmacist hands over: one quantity per item, in the same order as the items
    // (0 = not given). Ends as DISPENSED if everything was given in full, otherwise PARTIALLY_DISPENSED.
    public Result<Prescription> recordDispense(List<Integer> quantities) {
        if (status != PrescriptionStatus.PENDING) {
            return Result.fail("Prescription " + id + " is already " + status + ".");
        }
        if (quantities == null || quantities.size() != items.size()) {
            return Result.fail("Enter one quantity for each medication.");
        }
        // Check every quantity first, so nothing changes if one of them is wrong.
        boolean anything = false;
        boolean everything = true;
        for (int i = 0; i < items.size(); i++) {
            Integer given = quantities.get(i);
            PrescriptionItem item = items.get(i);
            if (given == null || given < 0 || given > item.getQuantity()) {
                return Result.fail(item.getMedicationName() + ": quantity must be between 0 and "
                        + item.getQuantity() + ".");
            }
            anything = anything || given > 0;
            everything = everything && given == item.getQuantity();
        }
        if (!anything) {
            return Result.fail("Enter a quantity for at least one medication, or reject the prescription.");
        }
        for (int i = 0; i < items.size(); i++) {
            items.get(i).setDispensedQuantity(quantities.get(i));
        }
        status = everything ? PrescriptionStatus.DISPENSED : PrescriptionStatus.PARTIALLY_DISPENSED;
        return Result.ok(this, "Prescription " + id + " is now " + status + ".");
    }

    // The pharmacist refuses the prescription (IF for ex wrong dose, expired). A reason is required.
    public Result<Prescription> reject(String reason) {
        if (status != PrescriptionStatus.PENDING) {
            return Result.fail("Prescription " + id + " is already " + status + ".");
        }
        if (reason == null || reason.isBlank()) {
            return Result.fail("Enter a reason for rejecting the prescription.");
        }
        status = PrescriptionStatus.REJECTED;
        rejectionReason = reason.trim();
        return Result.ok(this, "Prescription " + id + " was rejected.");
    }

    public boolean isPending() {
        return status == PrescriptionStatus.PENDING;
    }

    // A separate copy. Services change the copy and keep it only if saving works.
    public Prescription copy() {
        return new Prescription(this);
    }

    @Override
    public String getId() {
        return id;
    }

    public String getPatientId() {
        return patientId;
    }

    public String getPatientName() {
        return patientName;
    }

    public String getDoctorName() {
        return doctorName;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    // Read-only view: items change only through recordDispense().
    public List<PrescriptionItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public PrescriptionStatus getStatus() {
        return status;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }
}
