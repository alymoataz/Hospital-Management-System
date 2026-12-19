package careflow.service;

import careflow.model.AppointmentStatus;

// State pattern: each status is a class that knows which moves it allows.
// A move returns the next status, or null when it is not allowed.
public abstract class AppointmentState {

    public AppointmentStatus checkIn() {
        return null;
    }

    public AppointmentStatus start() {
        return null;
    }

    public AppointmentStatus complete() {
        return null;
    }

    public AppointmentStatus cancel() {
        return null;
    }

    public AppointmentStatus markNoShow() {
        return null;
    }

    public boolean canReschedule() {
        return false;
    }

    // Factory: the saved enum value is turned back into its State object
    public static AppointmentState of(AppointmentStatus status) {
        switch (status) {
            case BOOKED:
                return new BookedState();
            case CHECKED_IN:
                return new CheckedInState();
            case IN_PROGRESS:
                return new InProgressState();
            case COMPLETED:
                return new CompletedState();
            case CANCELLED:
                return new CancelledState();
            default:
                return new NoShowState();
        }
    }
}
