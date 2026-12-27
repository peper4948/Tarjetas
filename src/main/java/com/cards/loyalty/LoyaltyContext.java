package com.cards.loyalty;

import java.util.Objects;

/**
 * Contexto construido únicamente por un adaptador de servidor a partir del
 * usuario autenticado y del estado vigente de su empresa/suscripción.
 * No se debe deserializar desde una solicitud del cliente.
 */
public record LoyaltyContext(
        long tenantId,
        long actorId,
        LoyaltyRole role,
        boolean companyActive,
        boolean subscriptionActive) {

    public LoyaltyContext {
        if (tenantId <= 0 || actorId <= 0) {
            throw new IllegalArgumentException("Empresa y actor deben ser identificadores positivos");
        }
        Objects.requireNonNull(role, "role");
    }
}
