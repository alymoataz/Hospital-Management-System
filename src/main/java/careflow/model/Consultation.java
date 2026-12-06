package careflow.model;

import careflow.util.VisitNotifier;

public class Consultation {

    private String patientId;
    private String doctorId;
    private VitalSigns vitalSigns;
    private String diagnosis;
    private String notes;
    private boolean finished;
    private String prescriptionId;

    private VisitNotifier notifier;

    public Consultation(String patientId, String doctorId,
                        VisitNotifier notifier) {

        this.patientId = patientId;
        this.doctorId = doctorId;
        this.notifier = notifier;
        this.finished = false;
    }

    public void recordVitals(VitalSigns vitalSigns) {
        this.vitalSigns = vitalSigns;
    }

    public void addDiagnosis(String diagnosis) {
        this.diagnosis = diagnosis;
    }

    public void addNotes(String notes) {
        this.notes = notes;
    }

    public void displayConsultation() {

        System.out.println("\n--- MEDICAL CONSULTATION ---");
        System.out.println("Patient ID: " + patientId);
        System.out.println("Doctor ID: " + doctorId);

        if (vitalSigns != null) {
            vitalSigns.displayVitals();
        }

        System.out.println("Diagnosis: " + diagnosis);
        System.out.println("Notes: " + notes);
    }

    public Prescription createPrescription() {
        return new Prescription(patientId, doctorId,prescriptionId);
    }

    public void finishVisit() {

        if (finished) {
            System.out.println("This visit is already finished.");
            return;
        }

        finished = true;

        System.out.println("Visit finished successfully.");

        notifier.notifyVisitFinished(patientId);
    }
}
