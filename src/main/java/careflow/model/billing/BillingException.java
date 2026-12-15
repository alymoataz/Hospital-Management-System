package careflow.model.billing;

// Thrown when a billing action is not allowed: an invalid payment amount, paying an invoice
// that is already paid, an invoice that can't be found, or a save that failed.
// It is unchecked (extends IllegalStateException), so it can also pass through the
// "visit finished" call from the consultation module, whose screen shows the message.
public class BillingException extends IllegalStateException {

    private static final long serialVersionUID = 1L;

    public BillingException(String message) {
        super(message);
    }
}