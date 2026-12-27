package com.cards.billing;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/** Validation shared by the billing value objects; no persistence dependencies. */
final class BillingValues {
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("99999999.99");
    private static final LocalDate MIN_SQL_DATE = LocalDate.of(1000, 1, 1);
    private static final LocalDate MAX_SQL_DATE = LocalDate.of(9999, 12, 31);
    // The maximum possible calendar-month span between supported SQL dates.
    static final int MAX_SUBSCRIPTION_MONTHS = (9999 - 1000) * 12 + 11;

    private BillingValues() {
    }

    static void positiveId(long id, String field) {
        if (id <= 0) {
            throw new IllegalArgumentException(field + " must be positive");
        }
    }

    static BigDecimal money(BigDecimal amount, boolean zeroAllowed, String field) {
        if (amount == null || amount.signum() < 0 || (!zeroAllowed && amount.signum() == 0)
                || amount.compareTo(MAX_AMOUNT) > 0) {
            throw new IllegalArgumentException(field + " must be "
                    + (zeroAllowed ? "non-negative" : "positive") + " and fit DECIMAL(10,2)");
        }
        try {
            return amount.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException(field + " must have at most two decimal places", exception);
        }
    }

    static String requiredText(String value, int maxLength, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        String normalized = value.strip();
        if (normalized.codePointCount(0, normalized.length()) > maxLength) {
            throw new IllegalArgumentException(field + " has a maximum of " + maxLength + " characters");
        }
        return normalized;
    }

    static String optionalText(String value, int maxLength, String field) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return requiredText(value, maxLength, field);
    }

    static LocalDate sqlDate(LocalDate value, String field) {
        required(value, field);
        if (value.isBefore(MIN_SQL_DATE) || value.isAfter(MAX_SQL_DATE)) {
            throw new IllegalArgumentException(field + " must fit the MySQL DATE range 1000-01-01 through 9999-12-31");
        }
        return value;
    }

    static <T> T required(T value, String field) {
        if (value == null) {
            throw new IllegalArgumentException(field + " is required");
        }
        return value;
    }
}
