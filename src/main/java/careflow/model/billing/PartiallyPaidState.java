package careflow.model.billing;

import java.math.BigDecimal;

// PARTIALLY_PAID: part of the invoice is paid. More payments and new charges are allowed,
// but no discount, because the price was agreed when the first payment was made.
class PartiallyPaidState extends OpenInvoiceState {

    @Override
    public void applyDiscount(Invoice invoice, BigDecimal amount) {
        throw new BillingException("Invoice " + invoice.getId()
                + " is partially paid. A discount is only allowed before the first payment.");
    }
}