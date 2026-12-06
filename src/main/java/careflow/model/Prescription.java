package careflow.model;

import java.util.ArrayList;
import java.util.List;

public class Prescription {

    private String prescriptionId;
    private String patientId;
    private String doctorId;

    private List<PrescriptionItem> items = new ArrayList<>();

    public Prescription(String prescriptionId,
                        String patientId,
                        String doctorId) {

        this.prescriptionId = prescriptionId;
        this.patientId = patientId;
        this.doctorId = doctorId;
    }

    public void addItem(PrescriptionItem item) {
        items.add(item);
    }

    public String getPrescriptionId() {
        return prescriptionId;
    }

    public String getPatientId() {
        return patientId;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public void displayPrescription() {

        System.out.println("\n--- PRESCRIPTION ---");
        System.out.println("Patient ID: " + patientId);
        System.out.println("Doctor ID: " + doctorId);

        for (PrescriptionItem item : items) {
            item.displayPrescriptionItem();
            System.out.println("--------------------");
        }
    }

    public List<PrescriptionItem> getItems() {
        return new ArrayList<>(items);
    }
}





