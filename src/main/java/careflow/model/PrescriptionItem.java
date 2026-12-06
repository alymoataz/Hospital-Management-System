package careflow.model;

import careflow.util.Result;

import java.io.Serializable;

// One line of a prescription: which medication, how to take it, and how many units.
// The doctor creates items with the Builder below.
public class PrescriptionItem implements Serializable {

    // Version number for saved files.
    private static final long serialVersionUID = 1L;

    private final String medicationId;
    private final String medicationName;
    private final String dosage;        // e.g. "500 mg"
    private final String frequency;     // e.g. "3 times a day"
    private final String duration;      // e.g. "7 days"
    private final String instructions;  // e.g. "After meals" (optional)
    private final int quantity;         // units prescribed
    private int dispensedQuantity;      // units the pharmacist handed over

    // Private: an item can only come from the Builder, so it is never half-filled.
    private PrescriptionItem(Builder builder) {
        this.medicationId = builder.medicationId;
        this.medicationName = builder.medicationName;
        this.dosage = builder.dosage;
        this.frequency = builder.frequency;
        this.duration = builder.duration;
        this.instructions = builder.instructions;
        this.quantity = builder.quantity;
    }

    // Copy constructor used by copy().
    private PrescriptionItem(PrescriptionItem other) {
        this.medicationId = other.medicationId;
        this.medicationName = other.medicationName;
        this.dosage = other.dosage;
        this.frequency = other.frequency;
        this.duration = other.duration;
        this.instructions = other.instructions;
        this.quantity = other.quantity;
        this.dispensedQuantity = other.dispensedQuantity;
    }

    // Package-private: only Prescription records what was dispensed.
    void setDispensedQuantity(int dispensedQuantity) {
        this.dispensedQuantity = dispensedQuantity;
    }

    PrescriptionItem copy() {
        return new PrescriptionItem(this);
    }

    public String getMedicationId() {
        return medicationId;
    }

    public String getMedicationName() {
        return medicationName;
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

    public int getQuantity() {
        return quantity;
    }

    public int getDispensedQuantity() {
        return dispensedQuantity;
    }

    //Builder pattern (creational)
    public static class Builder {

        private final String medicationId;
        private final String medicationName;
        private String dosage = "";
        private String frequency = "";
        private String duration = "";
        private String instructions = "";
        private int quantity;

        // Starts from the medication the doctor picked from the pharmacy catalog.
        public Builder(Medication medication) {
            this.medicationId = medication.getId();
            this.medicationName = medication.getName();
        }

        public Builder dosage(String dosage) {
            this.dosage = clean(dosage);
            return this;
        }

        public Builder frequency(String frequency) {
            this.frequency = clean(frequency);
            return this;
        }

        public Builder duration(String duration) {
            this.duration = clean(duration);
            return this;
        }

        public Builder instructions(String instructions) {
            this.instructions = clean(instructions);
            return this;
        }

        public Builder quantity(int quantity) {
            this.quantity = quantity;
            return this;
        }

        // Checks the required fields, then returns the finished item or the reason it cannot be built.
        public Result<PrescriptionItem> build() {
            if (dosage.isEmpty()) {
                return Result.fail(medicationName + ": enter the dosage.");
            }
            if (frequency.isEmpty()) {
                return Result.fail(medicationName + ": enter how often to take it.");
            }
            if (duration.isEmpty()) {
                return Result.fail(medicationName + ": enter how long to take it.");
            }
            if (quantity < 1) {
                return Result.fail(medicationName + ": quantity must be at least 1.");
            }
            return Result.ok(new PrescriptionItem(this), medicationName + " added.");
        }

        private static String clean(String text) {
            return text == null ? "" : text.trim();
        }
    }
}
