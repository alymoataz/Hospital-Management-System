
package careflow.model;

public class QueueEntry implements Identifiable , java.io.Serializable{

    private String queueId;
    private String patientId;
    private String token;
    private String doctorId;
    private Priority priority;
    private QueueStatus status;

    public QueueEntry(String queueId,
                      String patientId,
                      String token,
                      String doctorId,
                      Priority priority) {

        this.queueId = queueId;
        this.patientId = patientId;
        this.token = token;
        this.doctorId = doctorId;
        this.priority = priority;
        this.status = QueueStatus.WAITING;
    }

    @Override
    public String getId() {
        return queueId;
    }

    @Override
    public void setId(String id) {
        this.queueId = id;
    }

    public String getQueueId() {
        return queueId;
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
