package careflow.service;

import careflow.model.AppointmentStatus;

public class BookedState extends AppointmentState {
    @Override
    public AppointmentStatus checkIn() {
        return AppointmentStatus.CHECKED_IN;
    }

    @Override
    public AppointmentStatus cancel() {
        return AppointmentStatus.CANCELLED;
    }

    @Override
    public AppointmentStatus markNoShow() {
        return AppointmentStatus.NO_SHOW;
    }

    @Override
    public boolean canReschedule() {
        return true;
    }
}
