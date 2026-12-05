package queue;

public class QueueEntry {
    private String patientId;
    private String token;
    private String doctorId;
    private String priority;
    private String status;

    public QueueEntry(String patientId, String token,
                      String doctorId, String priority) {

        this.patientId = patientId;
        this.token = token;
        this.doctorId = doctorId;
        this.priority = priority;
        this.status = "WAITING";
    }

    public String getDoctorId() {
        return doctorId;
    }

    public String getPatientId() {
        return patientId;
    }

    public String getPriority() {
        return priority;
    }

    public String getStatus() {
        return status;
    }

    public String getToken() {
        return token;
    }

    public void setStatus(String status) {
        this.status = status;
    }


}
}
