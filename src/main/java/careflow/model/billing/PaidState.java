package careflow.model.billing;

import careflow.util.Result;

import java.math.BigDecimal;

// PAID: the balance is settled, so the invoice is closed and cannot change anymore.
final class PaidState implements InvoiceState {

    @Override
    public Result<Invoice> addItem(Invoice invoice, InvoiceItem item) {
        return Result.fail("Invoice " + invoice.getId() + " is fully paid and cannot be changed.");
    }

    @Override
    public Result<Invoice> applyDiscount(Invoice invoice, BigDecimal amount) {
        return Result.fail("Invoice " + invoice.getId() + " is fully paid and cannot be changed.");
    }

    @Override
    public Result<Invoice> pay(Invoice invoice, BigDecimal amount) {
        return Result.fail("Invoice " + invoice.getId() + " is already fully paid.");
    }
}
