package careflow.util;

// The outcome of an operation: success or failure, a message for the user,
// and (on success) the object that was created or changed.
// Normal rule violations (wrong amount, not enough stock, ...) return a failed Result
// instead of throwing an exception, because they are expected situations, not errors.
// Generic: Result<Invoice>, Result<Medication>, Result<Prescription> all use this one class.
public final class Result<T> {

    private final boolean success;
    private final T value;
    private final String message;

    private Result(boolean success, T value, String message) {
        this.success = success;
        this.value = value;
        this.message = message;
    }

    // The operation worked and produced or changed 'value'.
    public static <T> Result<T> ok(T value, String message) {
        return new Result<>(true, value, message);
    }

    // The operation was refused and nothing was changed.
    public static <T> Result<T> fail(String message) {
        return new Result<>(false, null, message);
    }

    public boolean isSuccess() {
        return success;
    }

    // Only meaningful when isSuccess() is true.
    public T getValue() {
        return value;
    }

    public String getMessage() {
        return message;
    }
}
