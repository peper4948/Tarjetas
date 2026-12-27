package com.cards.loyalty;

import java.time.Instant;
import java.util.Objects;

/**
 * Evento de auditoría inmutable. En canjes, rewardSnapshot contiene el premio
 * vigente al realizarse la operación; su edición futura no altera el historial.
 */
public record LoyaltyMovement(
        long tenantId,
        long cardId,
        long clientId,
        long actorId,
        LoyaltyCommand command,
        int delta,
        int previousBalance,
        int resultingBalance,
        String rewardSnapshot,
        Instant occurredAt,
        long previousVersion,
        long resultingVersion) {

    public LoyaltyMovement {
        if (tenantId <= 0 || cardId <= 0 || clientId <= 0 || actorId <= 0) {
            throw new IllegalArgumentException("Identificadores inválidos de movimiento");
        }
        Objects.requireNonNull(command, "command");
        Objects.requireNonNull(occurredAt, "occurredAt");
        if (delta == 0 || previousBalance < 0 || resultingBalance < 0
                || (long) previousBalance + delta != resultingBalance) {
            throw new IllegalArgumentException("Saldos inconsistentes");
        }
        if (previousVersion < 0 || resultingVersion <= previousVersion
                || resultingVersion - previousVersion != 1) {
            throw new IllegalArgumentException("Versiones inconsistentes");
        }
        switch (command.type()) {
            case ADD -> {
                if (delta != command.quantity() || rewardSnapshot != null) {
                    throw new IllegalArgumentException("Movimiento de suma inválido");
                }
            }
            case CORRECTION -> {
                if (delta != -command.quantity() || rewardSnapshot != null) {
                    throw new IllegalArgumentException("Movimiento de corrección inválido");
                }
            }
            case REDEMPTION -> {
                if (delta >= 0 || resultingBalance != 0 || rewardSnapshot == null
                        || rewardSnapshot.isBlank()
                        || rewardSnapshot.codePointCount(0, rewardSnapshot.length()) > 255) {
                    throw new IllegalArgumentException("Movimiento de canje inválido");
                }
            }
        }
    }
}
