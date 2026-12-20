package careflow.service;

import careflow.model.AppointmentStatus;

public class CheckedInState extends AppointmentState {
    @Override
    public AppointmentStatus start() {
        return AppointmentStatus.IN_PROGRESS;
    }

    @Override
    public AppointmentStatus markNoShow() {
        return AppointmentStatus.NO_SHOW;
    }
}
