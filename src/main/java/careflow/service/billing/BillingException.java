package careflow.service.billing;

// Thrown only when a finished visit cannot be billed (bad visit data or the invoice could not be saved).
// Ordinary validation never throws; it returns a Result.
// Extends IllegalStateException so the consultation screen catches it and shows the message.
public class BillingException extends IllegalStateException {

    private static final long serialVersionUID = 1L;

    public BillingException(String message) {
        super(message);
    }
}