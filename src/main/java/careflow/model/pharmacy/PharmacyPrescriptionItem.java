package careflow.model.pharmacy;

import java.io.Serializable;

// One medicine on a prescription, for example "Amoxicillin 500mg x 21, 1 capsule every 8 hours".
public class PharmacyPrescriptionItem implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String medicationName;  // what the doctor wrote: a name ("Paracetamol 500mg") or an ID ("MED-1")
    private final int quantity;           // how many the doctor prescribed
    private final String instructions;    // how the patient takes it (can be empty)
    private int dispensedQuantity;        // how many the pharmacy gave (0 until dispensed)

    // Created only by PharmacyPrescription.Builder, which checks the values.
    PharmacyPrescriptionItem(String medicationName, int quantity, String instructions) {
        this.medicationName = medicationName;
        this.quantity = quantity;
        this.instructions = instructions;
    }

    // Used by copy().
    private PharmacyPrescriptionItem(PharmacyPrescriptionItem other) {
        this.medicationName = other.medicationName;
        this.quantity = other.quantity;
        this.instructions = other.instructions;
        this.dispensedQuantity = other.dispensedQuantity;
    }

    void setDispensedQuantity(int dispensedQuantity) {
        this.dispensedQuantity = dispensedQuantity;
    }

    PharmacyPrescriptionItem copy() {
        return new PharmacyPrescriptionItem(this);
    }

    public String getMedicationName() {
        return medicationName;
    }

    public int getQuantity() {
        return quantity;
    }

    public String getInstructions() {
        return instructions;
    }

    public int getDispensedQuantity() {
        return dispensedQuantity;
    }
}