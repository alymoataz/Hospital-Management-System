package careflow.model;

public class PrescriptionItem {

    private String prescriptionId;
    private String dosage;
    private String frequency;
    private String duration;
    private String instructions;

    public PrescriptionItem(String prescriptionId,
                            String dosage,
                            String frequency,
                            String duration,
                            String instructions) {

        this.prescriptionId = prescriptionId;
        this.dosage = dosage;
        this.frequency = frequency;
        this.duration = duration;
        this.instructions = instructions;
    }

    public String getPrescriptionId() {
        return prescriptionId;
    }

    public String getDosage() {
        return dosage;
    }

    public String getFrequency() {
        return frequency;
    }

    public String getDuration() {
        return duration;
    }

    public String getInstructions() {
        return instructions;
    }

    public void displayPrescriptionItem() {

        System.out.println("Prescription ID: " + prescriptionId);
        System.out.println("Dosage: " + dosage);
        System.out.println("Frequency: " + frequency);
        System.out.println("Duration: " + duration);
        System.out.println("Instructions: " + instructions);
    }
}
