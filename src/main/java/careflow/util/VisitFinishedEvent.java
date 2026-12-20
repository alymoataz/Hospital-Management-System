package careflow.util;

public class VisitFinishedEvent {

    private String consultationId;
    private String patientId;
    private String doctorId;

    public VisitFinishedEvent(String consultationId,
                              String patientId,
                              String doctorId) {

        this.consultationId = consultationId;
        this.patientId = patientId;
        this.doctorId = doctorId;
    }

    public String getConsultationId() {
        return consultationId;
    }

    public String getPatientId() {
        return patientId;
    }

    public String getDoctorId() {
        return doctorId;
    }
}