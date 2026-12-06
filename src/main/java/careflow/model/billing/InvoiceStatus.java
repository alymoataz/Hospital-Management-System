package careflow.model.billing;

// The three invoice states from the project description.
// Each status is linked to the object that holds its behavior (State pattern).
// Only this simple enum value is saved to the file; the behavior object comes back from it
// after loading, whatever file format the storage uses.
public enum InvoiceStatus {
    UNPAID(new UnpaidState()),                 // no payment recorded
    PARTIALLY_PAID(new PartiallyPaidState()),  // some amount paid, a balance remains
    PAID(new PaidState());                     // the balance is settled

    private final InvoiceState behavior;

    InvoiceStatus(InvoiceState behavior) {
        this.behavior = behavior;
    }

    // Package-private: only Invoice needs the behavior object.
    InvoiceState behavior() {
        return behavior;
    }
}
