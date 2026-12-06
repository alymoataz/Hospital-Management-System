package careflow.model;

import java.io.Serializable;

public class PrescriptionItem implements Serializable {

    private String medicationId;
    private String dosage;
    private String frequency;
    private String duration;
    private String instructions;
    private int quantity;

    public PrescriptionItem(String medicationId,
                            String dosage,
                            String frequency,
                            String duration,
                            String instructions,
                            int quantity) {

        this.medicationId = medicationId;
        this.dosage = dosage;
        this.frequency = frequency;
        this.duration = duration;
        this.instructions = instructions;
        this.quantity = quantity;
    }

    public String getMedicationId() { return medicationId; }
    public String getDosage() { return dosage; }
    public String getFrequency() { return frequency; }
    public String getDuration() { return duration; }
    public String getInstructions() { return instructions; }
    public int getQuantity() { return quantity; }

    public void displayPrescriptionItem() {
        System.out.println("Medication ID: " + medicationId);
        System.out.println("Dosage: " + dosage);
        System.out.println("Frequency: " + frequency);
        System.out.println("Duration: " + duration);
        System.out.println("Instructions: " + instructions);
        System.out.println("Quantity: " + quantity);
    }
}