package com.cards.billing;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Plain-Java regression checks, runnable without Maven or a database. */
public final class BillingChecks {
    private static final LocalDate JAN = LocalDate.of(2027, 1, 1);
    private static final LocalDate FEB = LocalDate.of(2027, 2, 1);
    private static final LocalDate MAR = LocalDate.of(2027, 3, 1);
    private static final Instant NOW = Instant.parse("2027-01-15T10:00:00Z");
    private static int passed;

    public static void main(String[] args) {
        runAll();
    }

    public static void runAll() {
        passed = 0;
        periodicity();
        subscriptions();
        payments();
        System.out.println("BillingChecks: " + passed + " checks passed");
    }

    private static void periodicity() {
        Periodicity monthly = new Periodicity(1, "Mensual", 1, money("100.00"), true);
        check(monthly.active() && monthly.months() == 1, "valid periodicity");
        check(monthly.price().equals(money("100.00")), "exact price");
        check(new Periodicity(2, "Gratis", 1, money("0"), true).price().equals(money("0.00")),
                "zero price allowed");
        expectFailure(() -> new Periodicity(1, "Mensual", 0, money("100"), true), "zero months");
        expectFailure(() -> new Periodicity(1, "Mensual", -1, money("100"), true), "negative months");
        expectFailure(() -> new Periodicity(1, "Mensual", Integer.MAX_VALUE, money("100"), true),
                "months cannot exceed MySQL date span");
        check(new Periodicity(1, "🚀".repeat(100), 1, money("100"), true).name().codePointCount(0, 200) == 100,
                "SQL VARCHAR name limit counts Unicode code points");
        expectFailure(() -> new Periodicity(1, "🚀".repeat(101), 1, money("100"), true),
                "periodicity name refuses excess Unicode characters");
        expectFailure(() -> new Periodicity(1, "Mensual", 1, money("-0.01"), true), "negative price");
        expectFailure(() -> new Periodicity(1, "Mensual", 1, money("100.001"), true), "no money rounding");
        expectFailure(() -> new Periodicity(1, "Mensual", 1, money("100000000.00"), true), "SQL precision bound");
        expectFailure(() -> new Periodicity(1, " ", 1, money("1.00"), true), "blank name");
        check(monthly.withPrice(money("120")).price().equals(money("120.00")), "new price");
        check(!monthly.deactivate().active() && monthly.active(), "immutable deactivation");
    }

    private static void subscriptions() {
        Periodicity monthly = new Periodicity(1, "Mensual", 1, money("100"), true);
        Periodicity newPrice = monthly.withPrice(money("125"));
        Subscription january = BillingPolicy.createSubscription(10, 7, monthly, JAN, JAN, List.of());
        check(january.companyId() == 7 && january.periodicityId() == 1, "company and periodicity reference");
        check(january.startsOn().equals(JAN) && january.endsBefore().equals(FEB), "exclusive end");
        check(january.isActiveOn(JAN) && january.isActiveOn(FEB.minusDays(1)), "start inclusive; last day active");
        check(!january.isActiveOn(JAN.minusDays(1)) && !january.isActiveOn(FEB), "outside period inactive");
        check(january.daysRemaining(FEB.minusDays(7)) == 7 && january.shouldWarnOn(FEB.minusDays(7)),
                "warning opens on seven days");
        check(!january.shouldWarnOn(FEB.minusDays(8)) && !january.shouldWarnOn(FEB), "outside warning window");
        check(january.daysRemaining(FEB) == 0, "expired has zero remaining");
        check(BillingPolicy.activeSubscriptionOn(7, JAN, List.of(january)).orElseThrow().equals(january),
                "active subscription lookup supports service-access gate");
        check(BillingPolicy.activeSubscriptionOn(7, FEB, List.of(january)).isEmpty(), "expiry blocks service access");
        expectFailure(() -> BillingPolicy.activeSubscriptionOn(8, JAN, List.of(january)), "foreign tenant service gate");
        check(january.price().equals(money("100.00")) && newPrice.price().equals(money("125.00")), "price snapshot");
        expectFailure(() -> BillingPolicy.createSubscription(11, 7, monthly.deactivate(), JAN, JAN, List.of()),
                "inactive periodicity");
        expectFailure(() -> BillingPolicy.createSubscription(11, 7, monthly, JAN.plusDays(15), FEB, List.of(january)),
                "overlapping subscription");
        expectFailure(() -> BillingPolicy.createSubscription(10, 7, monthly, FEB, FEB, List.of(january)),
                "duplicate subscription id");
        expectFailure(() -> BillingPolicy.createSubscription(11, 8, monthly, FEB, FEB, List.of(january)),
                "foreign tenant in subscription history");
        Subscription adjacent = BillingPolicy.createSubscription(11, 7, monthly, FEB, FEB, List.of(january));
        check(adjacent.startsOn().equals(FEB), "adjacent periods accepted");
        expectFailure(() -> BillingPolicy.createSubscription(12, 7, monthly, FEB, JAN.plusDays(15), List.of(january)),
                "new future period must be a renewal while current period is active");
        expectFailure(() -> BillingPolicy.createSubscription(12, 7, monthly, MAR, JAN, List.of(january)),
                "active period blocks new enrollment even when future date does not overlap");
        check(BillingPolicy.scheduledRenewalOn(7, JAN.plusDays(20), List.of(january)).isEmpty(),
                "no successor before a renewal has been scheduled");
        check(BillingPolicy.scheduledRenewalOn(7, JAN.plusDays(20), List.of(january, adjacent))
                        .orElseThrow().equals(adjacent),
                "upcoming contiguous period is discoverable for expiration notices");
        check(BillingPolicy.scheduledRenewalOn(7, FEB, List.of(january, adjacent)).isEmpty(),
                "starting the next period removes old renewal notice");
        check(BillingPolicy.activeSubscriptionOn(7, FEB, List.of(january, adjacent)).orElseThrow().equals(adjacent),
                "gate switches to adjacent period on boundary");
        Subscription corrupt = new Subscription(99, 7, 1, money("100"), JAN.plusDays(1), FEB, null);
        expectFailure(() -> BillingPolicy.activeSubscriptionOn(7, JAN.plusDays(2), List.of(january, corrupt)),
                "reject ambiguous active subscription from corrupt history");
        Subscription renewed = BillingPolicy.renewSubscription(12, 7, 10, newPrice, JAN.plusDays(20), List.of(january));
        check(renewed.startsOn().equals(FEB) && renewed.endsBefore().equals(MAR), "early renewal preserves days");
        check(renewed.price().equals(money("125.00")) && january.price().equals(money("100.00")),
                "renewal takes new price only");
        expectFailure(() -> BillingPolicy.renewSubscription(13, 7, 10, monthly, JAN.plusDays(20), List.of(january, renewed)),
                "overlapping repeated renewal");
        expectFailure(() -> BillingPolicy.renewSubscription(13, 7, 99, monthly, JAN, List.of(january)),
                "unknown prior subscription");
        expectFailure(() -> BillingPolicy.renewSubscription(13, 7, 10, monthly.deactivate(), JAN, List.of(january)),
                "cannot renew with inactive periodicity");
        Subscription late = BillingPolicy.renewSubscription(14, 7, 10, monthly, FEB.plusDays(10), List.of(january));
        check(late.startsOn().equals(FEB.plusDays(10)), "late renewal starts today");
        Subscription cancelled = BillingPolicy.cancelSubscription(7, 10, JAN.plusDays(10), List.of(january));
        check(cancelled.isCancelled() && !january.isCancelled(), "cancel immutable");
        check(cancelled.cancelledOn().equals(JAN.plusDays(10)) &&
                cancelled.endsBefore().equals(FEB) && cancelled.price().equals(january.price()), "cancel preserves history");
        check(cancelled.isActiveOn(JAN.plusDays(9)) && !cancelled.isActiveOn(JAN.plusDays(10)), "cancel effective day");
        check(BillingPolicy.activeSubscriptionOn(7, JAN.plusDays(10), List.of(cancelled)).isEmpty(),
                "cancelled subscription blocks service access");
        check(BillingPolicy.createSubscription(15, 7, monthly, JAN.plusDays(10), JAN.plusDays(10), List.of(cancelled)).startsOn()
                .equals(JAN.plusDays(10)), "replacement after cancellation");
        expectFailure(() -> BillingPolicy.createSubscription(15, 7, monthly, JAN.plusDays(9), JAN.plusDays(10), List.of(cancelled)),
                "cannot overwrite past active period");
        expectFailure(() -> BillingPolicy.cancelSubscription(7, 10, FEB, List.of(january)), "cannot cancel expired");
        expectFailure(() -> BillingPolicy.cancelSubscription(7, 11, JAN.plusDays(15), List.of(january, adjacent)),
                "future-period cancellation awaits policy decision");
        expectFailure(() -> BillingPolicy.cancelSubscription(7, 10, JAN.plusDays(11), List.of(cancelled)),
                "already cancelled");
        expectFailure(() -> BillingPolicy.cancelSubscription(8, 10, JAN.plusDays(10), List.of(january)),
                "cannot cancel other company");
        expectFailure(() -> BillingPolicy.renewSubscription(16, 7, 10, monthly, JAN.plusDays(20), List.of(cancelled)),
                "cancelled subscription cannot renew directly");
        Subscription leap = BillingPolicy.createSubscription(20, 7, monthly, LocalDate.of(2028, 1, 31), LocalDate.of(2028, 1, 31), List.of());
        check(leap.endsBefore().equals(LocalDate.of(2028, 2, 29)), "calendar month handles leap year");
        LocalDate minSql = LocalDate.of(1000, 1, 1);
        LocalDate maxMonth = LocalDate.of(9999, 12, 1);
        check(BillingPolicy.createSubscription(21, 7, monthly, minSql, minSql, List.of()).startsOn().equals(minSql),
                "minimum supported SQL date");
        expectFailure(() -> BillingPolicy.createSubscription(21, 7, monthly, minSql.minusDays(1), minSql, List.of()),
                "reject pre-1000 start date");
        expectFailure(() -> BillingPolicy.createSubscription(21, 7, monthly, JAN, minSql.minusDays(1), List.of()),
                "reject date reference outside SQL range");
        expectFailure(() -> BillingPolicy.createSubscription(21, 7, monthly, maxMonth, maxMonth, List.of()),
                "computed end must fit SQL date range");
        expectFailure(() -> new Subscription(21, 7, 1, money("10"), JAN, LocalDate.of(10000, 1, 1), null),
                "hydrated subscription end must fit SQL range");
        expectFailure(() -> BillingPolicy.activeSubscriptionOn(7, minSql.minusDays(1), List.of(january)),
                "eligibility date must fit SQL range");
        expectFailure(() -> BillingPolicy.renewSubscription(21, 7, 10, monthly, LocalDate.of(10000, 1, 1), List.of(january)),
                "renewal reference date must fit SQL range");
    }

    private static void payments() {
        Periodicity monthly = new Periodicity(1, "Mensual", 1, money("100"), true);
        Subscription first = BillingPolicy.createSubscription(10, 7, monthly, JAN, JAN, List.of());
        Payment payment = BillingPolicy.recordPayment(30, 7, first, money("100"), "SINPE", "ABC", NOW, List.of());
        check(payment.companyId() == 7 && payment.subscriptionId() == 10 && payment.paidAt().equals(NOW),
                "payment reference, tenant and date");
        check(payment.amount().equals(money("100.00")) && !payment.isVoided(), "record valid payment");
        Payment wide = BillingPolicy.recordPayment(32, 7, first, money("1"), "🚀".repeat(50), "🚀".repeat(100),
                NOW, List.of(payment));
        check(wide.method().codePointCount(0, wide.method().length()) == 50 &&
                wide.reference().codePointCount(0, wide.reference().length()) == 100,
                "payment text accepts SQL VARCHAR Unicode codepoint maxima");
        expectFailure(() -> BillingPolicy.recordPayment(32, 7, first, money("1"), "🚀".repeat(51), null,
                NOW, List.of(payment)), "payment method rejects excess Unicode characters");
        expectFailure(() -> BillingPolicy.recordPayment(32, 7, first, money("1"), "SINPE", "🚀".repeat(101),
                NOW, List.of(payment)), "payment reference rejects excess Unicode characters");
        expectFailure(() -> BillingPolicy.recordPayment(31, 7, first, money("0"), "SINPE", null, NOW, List.of()),
                "zero amount");
        expectFailure(() -> BillingPolicy.recordPayment(31, 7, first, money("-1"), "SINPE", null, NOW, List.of()),
                "negative amount");
        expectFailure(() -> BillingPolicy.recordPayment(31, 7, first, money("1.001"), "SINPE", null, NOW, List.of()),
                "fraction of cent");
        expectFailure(() -> BillingPolicy.recordPayment(31, 7, first, money("1"), " ", null, NOW, List.of()),
                "blank payment method");
        expectFailure(() -> BillingPolicy.recordPayment(31, 7, first, money("1"), "SINPE", null, null, List.of()),
                "missing date");
        expectFailure(() -> BillingPolicy.recordPayment(31, 8, first, money("1"), "SINPE", null, NOW, List.of()),
                "cannot record another company's payment");
        expectFailure(() -> BillingPolicy.recordPayment(30, 7, first, money("1"), "SINPE", null, NOW, List.of(payment)),
                "duplicate payment id");
        Payment voided = BillingPolicy.voidPayment(7, 30, NOW.plusSeconds(60), List.of(payment));
        check(voided.isVoided() && !payment.isVoided() && voided.voidedAt().equals(NOW.plusSeconds(60)),
                "void records date immutably");
        check(voided.amount().equals(payment.amount()) && voided.reference().equals(payment.reference()) &&
                voided.paidAt().equals(payment.paidAt()), "void preserves original data");
        expectFailure(() -> BillingPolicy.voidPayment(8, 30, NOW.plusSeconds(60), List.of(payment)),
                "cannot void another company's payment");
        expectFailure(() -> BillingPolicy.voidPayment(7, 30, NOW.minusSeconds(1), List.of(payment)),
                "void cannot precede payment");
        expectFailure(() -> BillingPolicy.voidPayment(7, 30, NOW.plusSeconds(120), List.of(voided)),
                "cannot void twice");
        Subscription next = BillingPolicy.createSubscription(11, 7, monthly, FEB, FEB, List.of(first));
        Payment nextPayment = BillingPolicy.recordPayment(31, 7, next, money("100"), "SINPE", "DEF", NOW, List.of(payment));
        check(BillingPolicy.paymentsForCompany(7, List.of(voided, nextPayment)).equals(List.of(voided, nextPayment)),
                "company payment view preserves all periods and voided history");
        expectFailure(() -> BillingPolicy.paymentsForCompany(8, List.of(voided)), "foreign company payment view");
        check(BillingPolicy.paymentsForSubscription(7, first, List.of(voided, nextPayment)).equals(List.of(voided)),
                "list includes voided history scoped to subscription");
        expectFailure(() -> BillingPolicy.paymentsForSubscription(8, first, List.of(payment)), "foreign subscription query");
        Subscription foreign = BillingPolicy.createSubscription(40, 8, monthly, JAN, JAN, List.of());
        Payment foreignPayment = BillingPolicy.recordPayment(41, 8, foreign, money("10"), "EFECTIVO", null, NOW, List.of());
        expectFailure(() -> BillingPolicy.paymentsForSubscription(7, first, List.of(payment, foreignPayment)),
                "reject mixed tenant payment history");
    }

    private static BigDecimal money(String value) {
        return new BigDecimal(value);
    }

    private static void check(boolean condition, String label) {
        if (!condition) {
            throw new AssertionError(label);
        }
        passed++;
    }

    private static void expectFailure(Runnable action, String label) {
        try {
            action.run();
        } catch (IllegalArgumentException expected) {
            passed++;
            return;
        }
        throw new AssertionError("Expected rejection: " + label);
    }
}
