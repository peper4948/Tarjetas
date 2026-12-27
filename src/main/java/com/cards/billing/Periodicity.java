package com.cards.billing;

import java.math.BigDecimal;

/** RF-05: a billing cadence, not a plan with separate features. */
public record Periodicity(long id, String name, int months, BigDecimal price, boolean active) {
    public Periodicity {
        BillingValues.positiveId(id, "periodicity id");
        name = BillingValues.requiredText(name, 100, "periodicity name");
        if (months <= 0 || months > BillingValues.MAX_SUBSCRIPTION_MONTHS) {
            throw new IllegalArgumentException("months must be a positive integer within the MySQL DATE range");
        }
        price = BillingValues.money(price, true, "price");
    }

    /** Changes the price for future subscriptions; previously issued ones keep their snapshot. */
    public Periodicity withPrice(BigDecimal newPrice) {
        return new Periodicity(id, name, months, newPrice, active);
    }

    public Periodicity deactivate() {
        return new Periodicity(id, name, months, price, false);
    }
}
