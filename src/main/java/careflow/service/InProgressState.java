package careflow.service;

import careflow.model.AppointmentStatus;

public class InProgressState extends AppointmentState {
    @Override
    public AppointmentStatus complete() {
        return AppointmentStatus.COMPLETED;
    }
}
