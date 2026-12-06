package careflow.service;

import careflow.model.QueueEntry;
import careflow.model.Priority;
import careflow.model.QueueStatus;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class QueueService {

    private List<QueueEntry> queue = new ArrayList<>();

    public QueueEntry checkIn(String patientId,
                              String token,
                              String doctorId,
                              Priority priority,
                              boolean hasAppointment) {

        if (!hasAppointment) {
            throw new IllegalArgumentException(
                    "Patient does not have an appointment."
            );
        }

        for (QueueEntry entry : queue) {

            if (entry.getPatientId().equals(patientId)
                    && entry.getStatus() != QueueStatus.COMPLETED
                    && entry.getStatus() != QueueStatus.NO_SHOW) {

                throw new IllegalArgumentException(
                        "Patient is already checked in."
                );
            }

            if (entry.getToken().equals(token)) {
                throw new IllegalArgumentException(
                        "This token is already in use."
                );
            }
        }

        QueueEntry entry = new QueueEntry(
                patientId, token, doctorId, priority
        );

        queue.add(entry);

        return entry;
    }

    public QueueEntry callNext() {

        queue.sort(
                Comparator.comparingInt(
                        entry -> entry.getPriority().ordinal()
                )
        );

        for (QueueEntry entry : queue) {

            if (entry.getStatus() == QueueStatus.WAITING) {

                entry.setStatus(QueueStatus.CALLED);

                return entry;
            }
        }

        return null;
    }

    public void markNoShow(String token) {

        for (QueueEntry entry : queue) {

            if (entry.getToken().equals(token)
                    && entry.getStatus() == QueueStatus.CALLED) {

                entry.setStatus(QueueStatus.NO_SHOW);
                return;
            }
        }

        throw new IllegalArgumentException(
                "No called patient found with this token."
        );
    }

    public void startConsultation(String token) {

        for (QueueEntry entry : queue) {

            if (entry.getToken().equals(token)
                    && entry.getStatus() == QueueStatus.CALLED) {

                entry.setStatus(QueueStatus.IN_CONSULTATION);
                return;
            }
        }

        throw new IllegalArgumentException(
                "Patient has not been called."
        );
    }

    public void completeVisit(String patientId) {

        for (QueueEntry entry : queue) {

            if (entry.getPatientId().equals(patientId)
                    && entry.getStatus() == QueueStatus.IN_CONSULTATION) {

                entry.setStatus(QueueStatus.COMPLETED);
                return;
            }
        }
    }

    public List<QueueEntry> getQueue() {
        return new ArrayList<>(queue);
    }
}