package com.cards.loyalty;

import java.util.Objects;

/**
 * Resultado puro. Si replayed es true, la tarjeta representa el estado actual
 * y el movimiento puede ser histórico: NO persistir otro movimiento ni outbox.
 */
public record LoyaltyResult(LoyaltyCard card, LoyaltyMovement movement, boolean replayed) {
    public LoyaltyResult {
        Objects.requireNonNull(card, "card");
        Objects.requireNonNull(movement, "movement");
        if (card.tenantId() != movement.tenantId() || card.cardId() != movement.cardId()
                || card.clientId() != movement.clientId()
                || card.version() < movement.resultingVersion()
                || (!replayed && card.version() != movement.resultingVersion())
                || (card.version() == movement.resultingVersion()
                    && card.stamps() != movement.resultingBalance())) {
            throw new IllegalArgumentException("Resultado y movimiento inconsistentes");
        }
    }
}
