package careflow.model.pharmacy;

// Where a prescription is in the pharmacy.
public enum DispenseStatus {

    PENDING("Pending"),
    DISPENSED("Dispensed"),
    PARTIALLY_DISPENSED("Partially dispensed"),
    REJECTED("Rejected");

    private final String label;

    DispenseStatus(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}