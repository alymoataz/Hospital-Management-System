package queue;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class QueueManager {

    private List<QueueEntry> queue = new ArrayList<>();

    // Check in a patient
    public String checkIn(String patientId, String token,
                          String doctorId, String priority,
                          boolean hasAppointment) {

        if (!hasAppointment) {
            return "Check-in rejected: Patient has no appointment.";
        }

        for (QueueEntry entry : queue) {
            if (entry.getPatientId().equals(patientId)
                    && (entry.getStatus().equals("WAITING")
                    || entry.getStatus().equals("CALLED"))) {

                return "Check-in rejected: Patient is already checked in.";
            }
        }

        QueueEntry newEntry = new QueueEntry(
                patientId, token, doctorId, priority
        );

        queue.add(newEntry);

        // HIGH priority patients come before NORMAL patients.
        queue.sort(Comparator.comparingInt(entry ->
                entry.getPriority().equalsIgnoreCase("HIGH") ? 0 : 1
        ));

        return "Patient checked in successfully. Token: " + token;
    }

    // Call the next patient
    public QueueEntry callNext() {

        for (QueueEntry entry : queue) {

            if (entry.getStatus().equals("WAITING")) {

                entry.setStatus("CALLED");

                System.out.println("Calling patient: "
                        + entry.getPatientId());

                System.out.println("Token: " + entry.getToken());

                return entry;
            }
        }

        System.out.println("The queue is empty.");
        return null;
    }

    // Mark a patient as not responding
    public String markNoResponse(String token) {

        for (QueueEntry entry : queue) {

            if (entry.getToken().equals(token)
                    && entry.getStatus().equals("CALLED")) {

                entry.setStatus("NO_RESPONSE");

                return "Patient did not respond. Token: " + token;
            }
        }

        return "No currently called patient found with this token.";
    }

    // Display all patients
    public void displayQueue() {

        System.out.println("\n--- HOSPITAL QUEUE ---");

        for (QueueEntry entry : queue) {

            System.out.println(
                    "Patient: " + entry.getPatientId()
                            + " | Token: " + entry.getToken()
                            + " | Priority: " + entry.getPriority()
                            + " | Status: " + entry.getStatus()
            );
        }
    }
}