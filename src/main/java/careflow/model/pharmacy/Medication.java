package careflow.model.pharmacy;

import careflow.model.Identifiable;
import careflow.model.billing.Money;

import java.math.BigDecimal;

// A medication in the pharmacy inventory.
public class Medication implements Identifiable {

    private static final long serialVersionUID = 1L;

    private String id;
    private final String name;
    private final BigDecimal unitPrice;
    private final int reorderLevel;   // at or below this stock the medication counts as "low stock"
    private int stock;

    public Medication(String id, String name, BigDecimal unitPrice, int stock, int reorderLevel) {
        if (id == null || id.isBlank()) {
            throw new PharmacyException("Medication ID is missing.");
        }
        if (name == null || name.isBlank()) {
            throw new PharmacyException("Enter the medication name.");
        }
        if (unitPrice == null || unitPrice.signum() <= 0) {
            throw new PharmacyException("Price must be greater than zero.");
        }
        if (Money.hasMoreThanTwoDecimals(unitPrice)) {
            throw new PharmacyException("Price can have at most 2 decimal places.");
        }
        if (stock < 0) {
            throw new PharmacyException("Stock cannot be negative.");
        }
        if (reorderLevel < 0) {
            throw new PharmacyException("Reorder level cannot be negative.");
        }
        this.id = id.trim();
        this.name = name.trim();
        this.unitPrice = Money.round(unitPrice);
        this.stock = stock;
        this.reorderLevel = reorderLevel;
    }

    // Used by copy().
    private Medication(Medication other) {
        this.id = other.id;
        this.name = other.name;
        this.unitPrice = other.unitPrice;
        this.stock = other.stock;
        this.reorderLevel = other.reorderLevel;
    }

    // New units arrived from the supplier.
    public void addStock(int quantity) {
        if (quantity < 1) {
            throw new PharmacyException("Quantity to add must be at least 1.");
        }
        if (quantity > Integer.MAX_VALUE - stock) {
            throw new PharmacyException("That quantity is too large.");
        }
        stock += quantity;
    }

    // Units leave the pharmacy when they are dispensed.
    // Scenario 1: dispensing a medication that is out of stock, or more than the stock.
    public void removeStock(int quantity) {
        if (quantity < 1) {
            throw new PharmacyException("Quantity to dispense must be at least 1.");
        }
        if (stock == 0) {
            throw new PharmacyException(name + " is out of stock.");
        }
        if (quantity > stock) {
            throw new PharmacyException("Only " + stock + " of " + name + " in stock, but " + quantity + " were asked for.");
        }
        stock -= quantity;
    }

    public boolean isLowStock() {
        return stock <= reorderLevel;
    }

    public boolean isOutOfStock() {
        return stock == 0;
    }

    // True when the given name is this medication's name (not case-sensitive).
    public boolean hasName(String otherName) {
        return otherName != null && name.equalsIgnoreCase(otherName.trim());
    }

    // True when what the doctor wrote is this medication's ID or name, e.g. "MED-1" or "paracetamol 500mg".
    public boolean matches(String written) {
        return written != null && (id.equalsIgnoreCase(written.trim()) || hasName(written));
    }

    // A separate copy. Services change the copy and keep it only if saving works.
    public Medication copy() {
        return new Medication(this);
    }

    @Override
    public String getId() {
        return id;
    }

    // Required by the team's Identifiable interface.
    @Override
    public void setId(String id) {
        if (id == null || id.isBlank()) {
            throw new PharmacyException("Medication ID is missing.");
        }
        this.id = id.trim();
    }

    public String getName() {
        return name;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public int getStock() {
        return stock;
    }

    public int getReorderLevel() {
        return reorderLevel;
    }

    @Override
    public String toString() {
        return name;
    }
}