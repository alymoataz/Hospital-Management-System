package prescription;

import java.util.ArrayList;
import java.util.List;

public class Prescription {

    private String patientId;
    private String doctorId;

    private List<Medication> medications = new ArrayList<>();

    public Prescription(String patientId, String doctorId) {
        this.patientId = patientId;
        this.doctorId = doctorId;
    }

    public void addMedication(Medication medication) {
        medications.add(medication);
    }

    public void displayPrescription() {

        System.out.println("\n--- PRESCRIPTION ---");
        System.out.println("Patient ID: " + patientId);
        System.out.println("Doctor ID: " + doctorId);

        for (Medication medication : medications) {
            medication.displayMedication();
            System.out.println("--------------------");
        }
    }

    public String getPatientId() {
        return patientId;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public List<Medication> getMedications() {
        return medications;
    }
}
