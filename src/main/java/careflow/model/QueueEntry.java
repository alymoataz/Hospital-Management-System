package careflow.model;

public class QueueEntry {

    private String patientId;
    private String token;
    private String doctorId;
    private Priority priority;
    private QueueStatus status;

    public QueueEntry(String patientId, String token,
                      String doctorId, Priority priority) {

        this.patientId = patientId;
        this.token = token;
        this.doctorId = doctorId;
        this.priority = priority;
        this.status = QueueStatus.WAITING;
    }

    public String getPatientId() {
        return patientId;
    }

    public String getToken() {
        return token;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public Priority getPriority() {
        return priority;
    }

    public QueueStatus getStatus() {
        return status;
    }

    public void setStatus(QueueStatus status) {
        this.status = status;
    }
}