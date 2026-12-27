package com.cards.billing;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * RF-06: immutable subscription period and price snapshot.
 *
 * The service period is [startsOn, endsBefore): the first day is inclusive
 * and the end date exclusive. Cancellation is effective from cancelledOn
 * without erasing the originally contracted dates or price.
 */
public record Subscription(
        long id,
        long companyId,
        long periodicityId,
        BigDecimal price,
        LocalDate startsOn,
        LocalDate endsBefore,
        LocalDate cancelledOn
) {
    public Subscription {
        BillingValues.positiveId(id, "subscription id");
        BillingValues.positiveId(companyId, "company id");
        BillingValues.positiveId(periodicityId, "periodicity id");
        price = BillingValues.money(price, true, "subscription price");
        BillingValues.sqlDate(startsOn, "start date");
        BillingValues.sqlDate(endsBefore, "exclusive end date");
        if (!startsOn.isBefore(endsBefore)) {
            throw new IllegalArgumentException("exclusive end date must follow start date");
        }
        if (cancelledOn != null) {
            BillingValues.sqlDate(cancelledOn, "cancellation date");
            if (cancelledOn.isBefore(startsOn) || !cancelledOn.isBefore(endsBefore)) {
                throw new IllegalArgumentException("cancellation must be within the contracted period");
            }
        }
    }

    public boolean isCancelled() {
        return cancelledOn != null;
    }

    public LocalDate effectiveEnd() {
        return isCancelled() ? cancelledOn : endsBefore;
    }

    public boolean isActiveOn(LocalDate date) {
        BillingValues.sqlDate(date, "date");
        return !date.isBefore(startsOn) && date.isBefore(effectiveEnd());
    }

    public long daysRemaining(LocalDate date) {
        return isActiveOn(date) ? ChronoUnit.DAYS.between(date, effectiveEnd()) : 0;
    }

    /**
     * Per-period expiry warning. An application should also query the company
     * history for a scheduled successor to distinguish a reminder from an
     * already arranged renewal.
     */
    public boolean shouldWarnOn(LocalDate date) {
        long remaining = daysRemaining(date);
        return remaining >= 1 && remaining <= 7;
    }

    Subscription cancelOn(LocalDate date) {
        if (isCancelled() || !isActiveOn(date)) {
            throw new IllegalArgumentException("only a currently active subscription can be cancelled");
        }
        return new Subscription(id, companyId, periodicityId, price, startsOn, endsBefore, date);
    }

    boolean overlaps(Subscription other) {
        // A same-day cancellation leaves an empty interval and is never overlapping.
        return startsOn.isBefore(effectiveEnd()) && other.startsOn.isBefore(other.effectiveEnd())
                && startsOn.isBefore(other.effectiveEnd()) && other.startsOn.isBefore(effectiveEnd());
    }
}
