package careflow.model.pharmacy;

// Thrown when a pharmacy action is not allowed: dispensing a medication that is unavailable
// or more than the stock, a prescription that is already handled, invalid input, or a save that failed.
// It is unchecked (extends IllegalStateException), like BillingException.
public class PharmacyException extends IllegalStateException {

    private static final long serialVersionUID = 1L;

    public PharmacyException(String message) {
        super(message);
    }
}