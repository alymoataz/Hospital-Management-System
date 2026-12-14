package careflow.model.pharmacy;

// The result of checking the stock for one medicine on a prescription ("check stock").
public class StockCheck {

    // How much of the medicine the pharmacy can give right now.
    public enum Availability {

        AVAILABLE("Available"),
        NOT_ENOUGH("Not enough stock"),
        OUT_OF_STOCK("Out of stock"),
        NOT_IN_INVENTORY("Not in inventory");

        private final String label;

        Availability(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private final PharmacyPrescriptionItem item;
    private final Medication medication;    // null when the medicine is not in the inventory
    private final int canDispense;          // how many can be given now (0 up to the prescribed quantity)
    private final Availability availability;

    public StockCheck(PharmacyPrescriptionItem item, Medication medication, int canDispense) {
        this.item = item;
        this.medication = medication;
        this.canDispense = canDispense;
        if (medication == null) {
            availability = Availability.NOT_IN_INVENTORY;
        } else if (medication.isOutOfStock()) {
            availability = Availability.OUT_OF_STOCK;
        } else if (canDispense < item.getQuantity()) {
            availability = Availability.NOT_ENOUGH;
        } else {
            availability = Availability.AVAILABLE;
        }
    }

    public boolean isAvailable() {
        return availability == Availability.AVAILABLE;
    }

    // A short sentence for error messages.
    public String describeProblem() {
        String name = getMedicationName();
        return switch (availability) {
            case NOT_IN_INVENTORY -> name + " is not in the inventory";
            case OUT_OF_STOCK -> name + " is out of stock";
            case NOT_ENOUGH -> name + ": " + item.getQuantity() + " prescribed, but only " + canDispense + " available";
            case AVAILABLE -> name + " is available";
        };
    }

    public PharmacyPrescriptionItem getItem() {
        return item;
    }

    public Medication getMedication() {
        return medication;
    }

    // The inventory name when the medication was found, otherwise what the doctor wrote.
    public String getMedicationName() {
        return medication == null ? item.getMedicationName() : medication.getName();
    }

    public int getPrescribed() {
        return item.getQuantity();
    }

    public int getInStock() {
        return medication == null ? 0 : medication.getStock();
    }

    public int getCanDispense() {
        return canDispense;
    }

    public Availability getAvailability() {
        return availability;
    }
}
