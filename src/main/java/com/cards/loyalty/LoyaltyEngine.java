package com.cards.loyalty;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import static com.cards.loyalty.LoyaltyException.Reason;

/**
 * Núcleo puro de RF-13/14/15. No efectúa I/O, no autentica ni garantiza por sí
 * solo unicidad o atomicidad entre procesos.
 *
 * Contrato del futuro adaptador transaccional:
 * 1. Construir context desde la sesión/principal autenticado (nunca del cliente).
 * 2. Buscar tarjeta, programa y actor por tenant; verificar estados y permisos.
 * 3. Bajo el mismo bloqueo/transacción, obtener el snapshot actual y buscar la
 *    operación previa mediante (tenantId, cardId, operationId).
 * 4. Invocar apply. Si no es replay, actualizar el saldo con previousVersion
 *    como precondición de la escritura, persistir movimiento inmutable con
 *    restricción UNIQUE para la clave anterior y evento de outbox en conjunto.
 * 5. Ante conflicto de concurrencia, repetir la lectura/comprobación dentro de
 *    otra transacción; nunca repetir a ciegas la suma o el canje.
 *
 * La versión de este motor protege únicamente el saldo. El adaptador Wallet
 * debe usar una revisión de contenido separada y monotónica, incrementada ante
 * cambios de saldo o diseño, y serializar los envíos por tarjeta/proveedor.
 * El outbox de una revisión antigua nunca debe sobrescribir contenido nuevo.
 *
 * En operaciones ya aplicadas se exige el contexto actual autorizado; el
 * resultado conserva el movimiento original y no revierte el saldo más nuevo.
 */
public final class LoyaltyEngine {
    private LoyaltyEngine() {}

    public static LoyaltyResult apply(
            LoyaltyCard card,
            LoyaltyContext context,
            LoyaltyCommand command,
            Optional<LoyaltyMovement> previousOperation,
            Instant occurredAt) {

        Objects.requireNonNull(card, "card");
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(command, "command");
        Objects.requireNonNull(previousOperation, "previousOperation");
        Objects.requireNonNull(occurredAt, "occurredAt");
        enforceAccess(card, context, command);

        if (previousOperation.isPresent()) {
            return replay(card, context, command, previousOperation.get());
        }

        int delta = switch (command.type()) {
            case ADD -> {
                if (command.quantity() > card.target() - card.stamps()) {
                    throw new LoyaltyException(Reason.LIMIT_EXCEEDED,
                            "La cantidad excede los sellos faltantes");
                }
                yield command.quantity();
            }
            case CORRECTION -> {
                if (command.quantity() > card.stamps()) {
                    throw new LoyaltyException(Reason.INSUFFICIENT_STAMPS,
                            "La tarjeta no tiene suficientes sellos");
                }
                yield -command.quantity();
            }
            case REDEMPTION -> {
                if (!card.rewardAvailable()) {
                    throw new LoyaltyException(Reason.INSUFFICIENT_STAMPS,
                            "La tarjeta aún no alcanza la meta");
                }
                yield -card.target();
            }
        };

        LoyaltyCard updated = card.withStamps(card.stamps() + delta);
        LoyaltyMovement movement = new LoyaltyMovement(
                card.tenantId(), card.cardId(), card.clientId(), context.actorId(),
                command, delta, card.stamps(), updated.stamps(),
                command.type() == LoyaltyOperation.REDEMPTION ? card.reward() : null,
                occurredAt, card.version(), updated.version());
        return new LoyaltyResult(updated, movement, false);
    }

    private static void enforceAccess(LoyaltyCard card, LoyaltyContext context, LoyaltyCommand command) {
        if (card.tenantId() != context.tenantId()) {
            throw new LoyaltyException(Reason.CROSS_TENANT, "Acceso denegado");
        }
        boolean manager = context.role() == LoyaltyRole.ADMIN;
        boolean employee = context.role() == LoyaltyRole.EMPLOYEE;
        if (!manager && (!employee || command.type() == LoyaltyOperation.CORRECTION)) {
            throw new LoyaltyException(Reason.ROLE_FORBIDDEN, "Acceso denegado");
        }
        if (!context.companyActive()) {
            throw new LoyaltyException(Reason.COMPANY_INACTIVE, "Empresa no activa");
        }
        if (!context.subscriptionActive()) {
            throw new LoyaltyException(Reason.SUBSCRIPTION_INACTIVE, "Suscripción no activa");
        }
        if (!card.clientActive()) {
            throw new LoyaltyException(Reason.CLIENT_INACTIVE, "Cliente no activo");
        }
        if (!card.cardActive()) {
            throw new LoyaltyException(Reason.CARD_INACTIVE, "Tarjeta no activa");
        }
    }

    private static LoyaltyResult replay(
            LoyaltyCard card, LoyaltyContext context, LoyaltyCommand command, LoyaltyMovement movement) {

        if (movement.tenantId() != card.tenantId() || movement.cardId() != card.cardId()
                || movement.clientId() != card.clientId()
                || !movement.command().operationId().equals(command.operationId())
                || movement.resultingVersion() > card.version()
                || (movement.resultingVersion() == card.version()
                    && movement.resultingBalance() != card.stamps())) {
            throw new LoyaltyException(Reason.INVALID_HISTORY, "Historial inconsistente");
        }
        if (movement.actorId() != context.actorId() || !movement.command().equals(command)) {
            throw new LoyaltyException(Reason.IDEMPOTENCY_CONFLICT,
                    "La operación ya existe con otro contenido");
        }
        return new LoyaltyResult(card, movement, true);
    }
}
