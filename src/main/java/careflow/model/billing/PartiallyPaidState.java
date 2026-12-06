package careflow.model.billing;

import careflow.util.Result;

import java.math.BigDecimal;

// PARTIALLY_PAID: some money was received. More payments and new charges are fine,
// but the discount is locked: changing the total now could make "paid" larger than the total.
final class PartiallyPaidState extends OpenInvoiceState {

    @Override
    public Result<Invoice> applyDiscount(Invoice invoice, BigDecimal amount) {
        return Result.fail("A discount can only be applied before the first payment.");
    }
}
