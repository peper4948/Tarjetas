package com.cards.billing;

import java.math.BigDecimal;
import java.time.Instant;

/** RF-07: a recorded payment; voiding preserves the original evidence. */
public record Payment(
        long id,
        long companyId,
        long subscriptionId,
        BigDecimal amount,
        String method,
        String reference,
        Instant paidAt,
        Instant voidedAt
) {
    public Payment {
        BillingValues.positiveId(id, "payment id");
        BillingValues.positiveId(companyId, "company id");
        BillingValues.positiveId(subscriptionId, "subscription id");
        amount = BillingValues.money(amount, false, "payment amount");
        method = BillingValues.requiredText(method, 50, "payment method");
        reference = BillingValues.optionalText(reference, 100, "payment reference");
        BillingValues.required(paidAt, "payment date");
        if (voidedAt != null && voidedAt.isBefore(paidAt)) {
            throw new IllegalArgumentException("void date must not precede payment date");
        }
    }

    public boolean isVoided() {
        return voidedAt != null;
    }

    Payment voidAt(Instant date) {
        BillingValues.required(date, "void date");
        if (isVoided()) {
            throw new IllegalArgumentException("payment is already voided");
        }
        return new Payment(id, companyId, subscriptionId, amount, method, reference, paidAt, date);
    }
}
