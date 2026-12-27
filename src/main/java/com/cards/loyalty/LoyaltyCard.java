package com.cards.loyalty;

import java.util.Objects;

/**
 * Snapshot inmutable de una tarjeta y del diseño vigente de su empresa.
 * La versión corresponde únicamente al saldo persistido y debe verificarse al
 * escribir. No representa la revisión del contenido publicado en Wallet:
 * esa revisión será independiente, monotónica y cambiará también al editar
 * el diseño.
 * La política de reducción de meta no está definida: un cambio de diseño
 * nunca deberá introducir un saldo superior a la meta en esta versión.
 */
public record LoyaltyCard(
        long tenantId,
        long cardId,
        long clientId,
        int stamps,
        int target,
        String reward,
        boolean clientActive,
        boolean cardActive,
        long version) {

    public LoyaltyCard {
        if (tenantId <= 0 || cardId <= 0 || clientId <= 0) {
            throw new IllegalArgumentException("Identificadores inválidos");
        }
        if (target <= 0 || stamps < 0 || stamps > target) {
            throw new IllegalArgumentException("Saldo fuera del intervalo 0..meta");
        }
        Objects.requireNonNull(reward, "reward");
        if (reward.isBlank() || reward.codePointCount(0, reward.length()) > 255) {
            throw new IllegalArgumentException("El premio debe contener entre 1 y 255 caracteres");
        }
        if (version < 0) {
            throw new IllegalArgumentException("Versión negativa");
        }
    }

    public boolean rewardAvailable() {
        return stamps == target && clientActive && cardActive;
    }

    LoyaltyCard withStamps(int newBalance) {
        return new LoyaltyCard(tenantId, cardId, clientId, newBalance, target, reward,
                clientActive, cardActive, Math.addExact(version, 1));
    }
}
