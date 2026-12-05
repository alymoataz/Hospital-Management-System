package consultation;

import observer.VisitNotifier;
import prescription.Prescription;

public class Consultation {

    private String patientId;
    private String doctorId;
    private Vitals vitals;
    private String diagnosis;
    private String notes;
    private boolean finished;

    private VisitNotifier notifier;

    public Consultation(String patientId, String doctorId,
                        VisitNotifier notifier) {

        this.patientId = patientId;
        this.doctorId = doctorId;
        this.notifier = notifier;
        this.finished = false;
    }

    public void recordVitals(Vitals vitals) {
        this.vitals = vitals;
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

        if (vitals != null) {
            vitals.displayVitals();
        }

        System.out.println("Diagnosis: " + diagnosis);
        System.out.println("Notes: " + notes);
    }

    public Prescription createPrescription() {
        return new Prescription(patientId, doctorId);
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
