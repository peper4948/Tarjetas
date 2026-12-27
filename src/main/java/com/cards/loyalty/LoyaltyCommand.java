package com.cards.loyalty;

import java.util.Objects;
import java.util.UUID;

/**
 * Payload canónico de una operación de fidelidad.
 * El mismo identificador debe reutilizarse en todos los reintentos de una
 * solicitud; cambiar su tipo, cantidad o motivo representa una colisión.
 */
public record LoyaltyCommand(
        UUID operationId,
        LoyaltyOperation type,
        int quantity,
        String reason) {

    public LoyaltyCommand {
        Objects.requireNonNull(operationId, "operationId");
        Objects.requireNonNull(type, "type");
        switch (type) {
            case ADD -> {
                if (quantity <= 0 || reason != null) {
                    throw new IllegalArgumentException("Suma positiva sin motivo de corrección");
                }
            }
            case CORRECTION -> {
                if (quantity <= 0 || reason == null || reason.isBlank()) {
                    throw new IllegalArgumentException("Corrección exige cantidad positiva y motivo");
                }
                reason = reason.strip();
                if (reason.codePointCount(0, reason.length()) > 255) {
                    throw new IllegalArgumentException("Motivo máximo de 255 caracteres");
                }
            }
            case REDEMPTION -> {
                if (quantity != 0 || reason != null) {
                    throw new IllegalArgumentException("El canje usa la meta vigente, no una cantidad solicitada");
                }
            }
        }
    }

    public static LoyaltyCommand add(UUID operationId, int quantity) {
        return new LoyaltyCommand(operationId, LoyaltyOperation.ADD, quantity, null);
    }

    public static LoyaltyCommand correct(UUID operationId, int quantity, String reason) {
        return new LoyaltyCommand(operationId, LoyaltyOperation.CORRECTION, quantity, reason);
    }

    public static LoyaltyCommand redeem(UUID operationId) {
        return new LoyaltyCommand(operationId, LoyaltyOperation.REDEMPTION, 0, null);
    }
}
