package careflow.service;

import careflow.storage.FileHandler;
import careflow.model.QueueEntry;
import careflow.model.Priority;
import careflow.model.QueueStatus;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import careflow.util.VisitFinishedEvent;
import careflow.util.VisitFinishedListener;

public class QueueService implements VisitFinishedListener {

    private ArrayList<QueueEntry> queue;

    public QueueService() {
        queue = FileHandler.<QueueEntry>load("queue");
    }

    public QueueEntry checkIn(String patientId,
                              String doctorId,
                              Priority priority) {

        if (patientId == null || patientId.trim().isEmpty()) {
            throw new IllegalArgumentException("Patient ID is required.");
        }
        if (doctorId == null || doctorId.trim().isEmpty()) {
            throw new IllegalArgumentException("Doctor ID is required.");
        }




        for (QueueEntry entry : queue) {

            if (entry.getPatientId().equals(patientId)
                    && entry.getStatus() != QueueStatus.COMPLETED
                    && entry.getStatus() != QueueStatus.NO_SHOW) {

                throw new IllegalArgumentException(
                        "Patient is already checked in."
                );
            }
        }

        String queueId = FileHandler.nextId("QUE", queue);
        String token = "A-" + queueId.substring(queueId.lastIndexOf("-") + 1);

        QueueEntry entry = new QueueEntry(
                queueId,
                patientId,
                token,
                doctorId,
                priority
        );

        queue.add(entry);
        FileHandler.save("queue", queue);
        return entry;
    }

    public boolean isCheckedIn(String patientId) {
        for (QueueEntry entry : queue) {
            if (entry.getPatientId().equals(patientId)
                    && entry.getStatus() != QueueStatus.COMPLETED
                    && entry.getStatus() != QueueStatus.NO_SHOW) {
                return true;
            }
        }
        return false;
    }

    public QueueEntry callNext(String doctorId) {

        queue.sort(
                Comparator.comparingInt(
                        entry -> entry.getPriority().ordinal()
                )
        );

        for (QueueEntry entry : queue) {

            if (entry.getStatus() == QueueStatus.WAITING
                    && entry.getDoctorId().equals(doctorId)) {

                entry.setStatus(QueueStatus.CALLED);
                FileHandler.save("queue", queue);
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
                FileHandler.save("queue", queue);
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
                FileHandler.save("queue", queue);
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
                FileHandler.save("queue", queue);
                return;
            }
        }
    }

    public List<QueueEntry> getQueue() {
        return new ArrayList<>(queue);
    }

    @Override
    public void onVisitFinished(VisitFinishedEvent event) {
        completeVisit(event.getPatientId());
    }
}