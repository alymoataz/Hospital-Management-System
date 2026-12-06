package careflow.model.billing;

import careflow.util.Result;

import java.math.BigDecimal;

// ===== State pattern (behavioral) =====
// What an invoice allows depends on its status:
//
//                    add item   discount   payment
//   UNPAID             yes        yes        yes
//   PARTIALLY_PAID     yes        no         yes
//   PAID               no         no         no
//
// Each status has its own class (UnpaidState, PartiallyPaidState, PaidState) instead of
// if/else checks inside Invoice. The states also decide the next status (the transitions).
// Adding a new status means adding a class and one enum constant (Open/Closed principle),
// and every state can stand in for this interface (Liskov substitution).
interface InvoiceState {

    Result<Invoice> addItem(Invoice invoice, InvoiceItem item);

    Result<Invoice> applyDiscount(Invoice invoice, BigDecimal amount);

    Result<Invoice> pay(Invoice invoice, BigDecimal amount);
}
