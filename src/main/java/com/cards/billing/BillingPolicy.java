package com.cards.billing;

import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.ToLongFunction;

/**
 * Domain operations for RF-05/06/07.
 *
 * These methods assume an authorized application service provides the company
 * and its complete, consistent history. Mixed-tenant histories are rejected.
 * The future persistence adapter must read/check/write within one transaction
 * that serializes writes per company; this pure policy cannot guarantee that
 * a concurrent database writer uses the same history.
 */
public final class BillingPolicy {
    private BillingPolicy() {
    }

    /**
     * New enrollment, distinct from renewal. A current active subscription
     * requires the renewal flow even if the requested start would not overlap.
     * The caller must derive today from the server's business clock, not from
     * a client-supplied field.
     */
    public static Subscription createSubscription(
            long id, long companyId, Periodicity periodicity, LocalDate start, LocalDate today,
            List<Subscription> history
    ) {
        validateHistory(companyId, history, Subscription::companyId, Subscription::id);
        BillingValues.sqlDate(today, "server reference date");
        if (history.stream().anyMatch(subscription -> subscription.isActiveOn(today))) {
            throw new IllegalArgumentException("company already has an active subscription; use renewal");
        }
        return createNonOverlappingPeriod(id, companyId, periodicity, start, history);
    }

    private static Subscription createNonOverlappingPeriod(
            long id, long companyId, Periodicity periodicity, LocalDate start, List<Subscription> history
    ) {
        BillingValues.required(periodicity, "periodicity");
        BillingValues.sqlDate(start, "start date");
        if (!periodicity.active()) {
            throw new IllegalArgumentException("periodicity is inactive");
        }
        LocalDate end;
        try {
            end = start.plusMonths(periodicity.months());
            BillingValues.sqlDate(end, "computed exclusive end date");
        } catch (DateTimeException | ArithmeticException exception) {
            throw new IllegalArgumentException("subscription end date is out of range", exception);
        }
        Subscription result = new Subscription(id, companyId, periodicity.id(), periodicity.price(), start, end, null);
        for (Subscription previous : history) {
            if (previous.id() == id) {
                throw new IllegalArgumentException("subscription id already exists");
            }
            if (result.overlaps(previous)) {
                throw new IllegalArgumentException("subscription periods cannot overlap");
            }
        }
        return result;
    }

    /** Anticipated renewal starts on the old exclusive end; renewal after expiry starts today. */
    public static Subscription renewSubscription(
            long id, long companyId, long previousId, Periodicity periodicity, LocalDate today,
            List<Subscription> history
    ) {
        validateHistory(companyId, history, Subscription::companyId, Subscription::id);
        BillingValues.sqlDate(today, "renewal date");
        Subscription previous = subscriptionById(previousId, history);
        if (previous.isCancelled()) {
            throw new IllegalArgumentException("a cancelled subscription cannot be renewed directly");
        }
        LocalDate start = today.isBefore(previous.endsBefore()) ? previous.endsBefore() : today;
        return createNonOverlappingPeriod(id, companyId, periodicity, start, history);
    }

    /**
     * Cancels only the selected active period. Cancellation of a scheduled
     * future renewal, or automatic cancellation of a successor, needs a
     * separate business policy and is not silently performed by this method.
     */
    public static Subscription cancelSubscription(
            long companyId, long subscriptionId, LocalDate date, List<Subscription> history
    ) {
        validateHistory(companyId, history, Subscription::companyId, Subscription::id);
        BillingValues.sqlDate(date, "cancellation date");
        return subscriptionById(subscriptionId, history).cancelOn(date);
    }

    /**
     * Service eligibility for the selected day. The application must also
     * verify the company is active and enforce the caller's permissions.
     * An empty result means registrations, stamps, redemptions and
     * notifications must be blocked while read-only access can remain.
     */
    public static Optional<Subscription> activeSubscriptionOn(
            long companyId, LocalDate date, List<Subscription> history
    ) {
        validateHistory(companyId, history, Subscription::companyId, Subscription::id);
        BillingValues.sqlDate(date, "eligibility date");
        List<Subscription> active = history.stream()
                .filter(subscription -> subscription.isActiveOn(date))
                .toList();
        if (active.size() > 1) {
            throw new IllegalArgumentException("more than one subscription is active");
        }
        return active.stream().findFirst();
    }

    /**
     * Returns a scheduled contiguous successor of the current active
     * subscription. An expiry banner can use this to show the already
     * scheduled renewal instead of asking for a duplicate renewal.
     * This does not modify dates, suppress notifications or cancel periods.
     */
    public static Optional<Subscription> scheduledRenewalOn(
            long companyId, LocalDate date, List<Subscription> history
    ) {
        Optional<Subscription> active = activeSubscriptionOn(companyId, date, history);
        if (active.isEmpty()) {
            return Optional.empty();
        }
        LocalDate nextStart = active.get().endsBefore();
        List<Subscription> successors = history.stream()
                .filter(subscription -> !subscription.isCancelled() && subscription.startsOn().equals(nextStart))
                .toList();
        if (successors.size() > 1) {
            throw new IllegalArgumentException("more than one renewal is scheduled");
        }
        return successors.stream().findFirst();
    }

    public static Payment recordPayment(
            long id, long companyId, Subscription subscription, BigDecimal amount, String method,
            String reference, Instant paidAt, List<Payment> history
    ) {
        validateHistory(companyId, history, Payment::companyId, Payment::id);
        requireCompany(companyId, BillingValues.required(subscription, "subscription").companyId());
        if (history.stream().anyMatch(payment -> payment.id() == id)) {
            throw new IllegalArgumentException("payment id already exists");
        }
        return new Payment(id, companyId, subscription.id(), amount, method, reference, paidAt, null);
    }

    public static Payment voidPayment(long companyId, long paymentId, Instant date, List<Payment> history) {
        validateHistory(companyId, history, Payment::companyId, Payment::id);
        Payment payment = history.stream()
                .filter(candidate -> candidate.id() == paymentId)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("payment not found"));
        return payment.voidAt(date);
    }

    /** Complete immutable company payment view, including voided payments and all periods. */
    public static List<Payment> paymentsForCompany(long companyId, List<Payment> history) {
        validateHistory(companyId, history, Payment::companyId, Payment::id);
        return List.copyOf(history);
    }

    /** Includes voided records for the audit trail; never crosses company boundaries. */
    public static List<Payment> paymentsForSubscription(
            long companyId, Subscription subscription, List<Payment> history
    ) {
        validateHistory(companyId, history, Payment::companyId, Payment::id);
        requireCompany(companyId, BillingValues.required(subscription, "subscription").companyId());
        return history.stream().filter(payment -> payment.subscriptionId() == subscription.id()).toList();
    }

    private static Subscription subscriptionById(long id, List<Subscription> history) {
        return history.stream()
                .filter(subscription -> subscription.id() == id)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("subscription not found"));
    }

    private static void requireCompany(long expected, long actual) {
        if (expected != actual) {
            throw new IllegalArgumentException("record does not belong to the selected company");
        }
    }

    private static <T> void validateHistory(
            long companyId, List<T> history, ToLongFunction<T> companyOf, ToLongFunction<T> idOf
    ) {
        BillingValues.positiveId(companyId, "company id");
        BillingValues.required(history, "history");
        Set<Long> identifiers = new HashSet<>();
        for (T entry : history) {
            BillingValues.required(entry, "history entry");
            requireCompany(companyId, companyOf.applyAsLong(entry));
            if (!identifiers.add(idOf.applyAsLong(entry))) {
                throw new IllegalArgumentException("duplicate record in history");
            }
        }
    }
}
