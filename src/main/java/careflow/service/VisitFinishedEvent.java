package careflow.service;

import java.math.BigDecimal;

// PLACEHOLDER for P3's "visit finished" event: the data billing needs to create the invoice.
// When you merge: delete this file and use P3's real event. Agree with P3 that it carries these values.
public final class VisitFinishedEvent {

    private final String visitId;
    private final String patientId;
    private final String patientName;
    private final String doctorName;
    private final BigDecimal consultationFee;  // P3 reads it from the doctor's profile (P2)

    public VisitFinishedEvent(String visitId, String patientId, String patientName, String doctorName,
                              BigDecimal consultationFee) {
        this.visitId = visitId;
        this.patientId = patientId;
        this.patientName = patientName;
        this.doctorName = doctorName;
        this.consultationFee = consultationFee;
    }

    public String getVisitId() {
        return visitId;
    }

    public String getPatientId() {
        return patientId;
    }

    public String getPatientName() {
        return patientName;
    }

    public String getDoctorName() {
        return doctorName;
    }

    public BigDecimal getConsultationFee() {
        return consultationFee;
    }
}
