
package careflow.model;

import careflow.util.VisitNotifier;
import careflow.service.ConsultationService;

public class Consultation
        implements Identifiable, java.io.Serializable {

    private transient VisitNotifier notifier;

    private String consultationId;
    private String patientId;
    private String doctorId;
    private String symptoms;
    private VitalSigns vitalSigns;
    private String diagnosis;
    private String notes;

    private boolean finished;
    private Prescription prescription;


    public Consultation(String consultationId, String patientId,
                        String doctorId, VisitNotifier notifier) {

        this(consultationId, patientId, doctorId, notifier,
                null, null, null, null, false, null);
    }
    public Consultation(String consultationId, String patientId,
                        String doctorId,VisitNotifier notifier, String symptoms, VitalSigns vitalSigns,
                        String diagnosis, String notes, boolean finished,
                        Prescription prescription) {
        this.consultationId = consultationId;
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.notifier = notifier;
        this.symptoms = symptoms;
        this.vitalSigns = vitalSigns;
        this.diagnosis = diagnosis;
        this.notes = notes;
        this.finished = finished;
        this.prescription = prescription;
    }

    // ID methods
    @Override
    public String getId() {
        return consultationId;
    }

    @Override
    public void setId(String id) {
        this.consultationId = id;
    }

    // Vital signs
    public void recordVitals(VitalSigns vitalSigns) {
        this.vitalSigns = vitalSigns;
    }

    public void setVitalSigns(VitalSigns vitalSigns) {
        this.vitalSigns = vitalSigns;
    }

    public VitalSigns getVitalSigns() {
        return vitalSigns;
    }

    // Diagnosis
    public void addDiagnosis(String diagnosis) {
        this.diagnosis = diagnosis;
    }

    public void setDiagnosis(String diagnosis) {
        this.diagnosis = diagnosis;
    }

    public String getDiagnosis() {
        return diagnosis;
    }

    // Notes
    public void addNotes(String notes) {
        this.notes = notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public String getNotes() {
        return notes;
    }

    public String getSymptoms() {
        return symptoms;
    }

    public void setSymptoms(String symptoms) {
        this.symptoms = symptoms;
    }
    // Display consultation
    public void displayConsultation() {

        System.out.println("\n--- MEDICAL CONSULTATION ---");
        System.out.println("Consultation ID: " + consultationId);
        System.out.println("Patient ID: " + patientId);
        System.out.println("Doctor ID: " + doctorId);

        if (vitalSigns != null) {
            vitalSigns.displayVitals();
        }

        System.out.println("Diagnosis: " + diagnosis);
        System.out.println("Notes: " + notes);
    }

    // Prescription
    public Prescription createPrescription(String prescriptionId) {

        if (prescription == null) {
            prescription = new Prescription(
                    prescriptionId,
                    patientId,
                    doctorId
            );
        }

        return prescription;
    }

    public Prescription getPrescription() {
        return prescription;
    }

    public void setPrescription(Prescription prescription) {
        this.prescription = prescription;
    }


    // Finish visit
    public void finishVisit() {

        if (finished) {
            System.out.println("This visit is already finished.");
            return;
        }

        finished = true;
        System.out.println("Visit finished successfully.");
    }

    // Other getters
    public String getConsultationId() {
        return consultationId;
    }

    public String getPatientId() {
        return patientId;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public boolean isFinished() {
        return finished;
    }

    public void setFinished(boolean finished) {
        this.finished = finished;
    }

    public void setNotifier(VisitNotifier notifier) {
        this.notifier = notifier;
    }
}
