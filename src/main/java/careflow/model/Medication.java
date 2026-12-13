package careflow.model;

import careflow.util.Money;
import careflow.util.Result;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Objects;

// A medication the pharmacy keeps in its inventory.
public class Medication implements Identifiable, Serializable {

    // Version number for saved files.
    private static final long serialVersionUID = 1L;

    private String id;
    private final String name;
    private final BigDecimal unitPrice;
    private final int reorderLevel;  // at or below this stock the medication counts as "low stock"
    private int stock;

    public Medication(String id, String name, BigDecimal unitPrice, int stock, int reorderLevel) {
        this.id = Objects.requireNonNull(id);
        this.name = Objects.requireNonNull(name);
        this.unitPrice = Money.round(unitPrice);
        this.stock = stock;
        this.reorderLevel = reorderLevel;
    }

    // New units arrived from the supplier.
    public Result<Medication> addStock(int quantity) {
        if (quantity < 1) {
            return Result.fail("Quantity to add must be at least 1.");
        }
        stock += quantity;
        return Result.ok(this, "Added " + quantity + " units of " + name + ". Stock is now " + stock + ".");
    }

    // Units leave the pharmacy when dispensing.
    // Scenario 1: dispensing unavailable medication and dispensing more than the stock.
    public Result<Medication> removeStock(int quantity) {
        if (quantity < 1) {
            return Result.fail("Quantity to dispense must be at least 1.");
        }
        if (stock == 0) {
            return Result.fail(name + " is out of stock.");
        }
        if (quantity > stock) {
            return Result.fail("Only " + stock + " units of " + name + " are in stock (asked for " + quantity + ").");
        }
        stock -= quantity;
        return Result.ok(this, "Took " + quantity + " units of " + name + ".");
    }

    public boolean isLowStock() {
        return stock <= reorderLevel;
    }

    // A separate copy. Services change the copy and keep it only if saving works.
    public Medication copy() {
        return new Medication(id, name, unitPrice, stock, reorderLevel);
    }

    @Override
    public String getId() {
        return id;
    }

    @Override
    public void setId(String id) {
        this.id = Objects.requireNonNull(id);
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
}