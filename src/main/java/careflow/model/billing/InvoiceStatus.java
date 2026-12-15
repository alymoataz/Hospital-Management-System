package careflow.model.billing;

// The 3 statuses of an invoice. Each status is linked to the state object that holds its rules.
// The invoice saves only this enum (easy to save to a file) and asks it for the matching state.
public enum InvoiceStatus {

    UNPAID("Unpaid", new UnpaidState()),
    PARTIALLY_PAID("Partially paid", new PartiallyPaidState()),
    PAID("Paid", new PaidState());

    private final String label;
    private final InvoiceState state;

    InvoiceStatus(String label, InvoiceState state) {
        this.label = label;
        this.state = state;
    }

    // The object that decides what is allowed in this status (State pattern).
    InvoiceState state() {
        return state;
    }

    @Override
    public String toString() {
        return label;
    }
}