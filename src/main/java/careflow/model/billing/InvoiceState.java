package careflow.model.billing;

import java.math.BigDecimal;

// State pattern (behavioral).
// Each invoice status (UNPAID, PARTIALLY_PAID, PAID) has its own class that decides which
// actions are allowed and which status comes next. Invoice forwards every action to the state
// of its current status, so Invoice itself has no if/else on its status.
// A new status only needs a new class and one enum constant (Open/Closed principle).
interface InvoiceState {

    void addItem(Invoice invoice, InvoiceItem item);

    void applyDiscount(Invoice invoice, BigDecimal amount);

    void pay(Invoice invoice, BigDecimal amount);
}