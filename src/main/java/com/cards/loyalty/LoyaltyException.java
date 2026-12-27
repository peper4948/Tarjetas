package com.cards.loyalty;

/** Error de dominio tipado para que los futuros controladores no dependan de mensajes. */
public final class LoyaltyException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public enum Reason {
        CROSS_TENANT,
        ROLE_FORBIDDEN,
        COMPANY_INACTIVE,
        SUBSCRIPTION_INACTIVE,
        CLIENT_INACTIVE,
        CARD_INACTIVE,
        LIMIT_EXCEEDED,
        INSUFFICIENT_STAMPS,
        IDEMPOTENCY_CONFLICT,
        INVALID_HISTORY
    }

    private final Reason reason;

    public LoyaltyException(Reason reason, String message) {
        super(message);
        this.reason = java.util.Objects.requireNonNull(reason, "reason");
    }

    public Reason reason() {
        return reason;
    }
}
