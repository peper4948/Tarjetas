package com.cards.loyalty;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Checks ejecutables con el JDK, también invocados por LoyaltyTest bajo Maven. */
public final class LoyaltyChecks {
    private static final Instant NOW = Instant.parse("2026-12-27T12:00:00Z");
    private static final LoyaltyContext ADMIN = new LoyaltyContext(
            1, 11, LoyaltyRole.ADMIN, true, true);
    private static final LoyaltyContext EMPLOYEE = new LoyaltyContext(
            1, 12, LoyaltyRole.EMPLOYEE, true, true);
    private static int checks;

    public static void main(String[] args) {
        checks = 0;
        grantAndReachGoal();
        validateCommand();
        rejectOverflowAndExcess();
        tenantAndRoleChecks();
        activeAndSubscriptionChecks();
        correctionWithAudit();
        redemptionWithSnapshot();
        idempotencyAndCollision();
        rejectInvalidHistoricalBalance();
        rejectPartialRedemptionMovement();
        unicodeTextLimits();
        rejectReplaySnapshotMismatch();
        System.out.println("LoyaltyChecks: " + checks + " checks OK");
    }

    private static LoyaltyCard card(int stamps) {
        return new LoyaltyCard(1, 21, 31, stamps, 10, "Café", true, true, 0);
    }

    private static LoyaltyResult apply(LoyaltyCard card, LoyaltyContext actor, LoyaltyCommand command) {
        return LoyaltyEngine.apply(card, actor, command, Optional.empty(), NOW);
    }

    private static void grantAndReachGoal() {
        var original = card(8);
        var grant = LoyaltyCommand.add(UUID.randomUUID(), 2);
        var result = apply(original, EMPLOYEE, grant);
        check(result.card().stamps() == 10 && result.card().version() == 1,
                "Otorgamiento actualiza saldo y versión");
        check(original.stamps() == 8 && original.version() == 0,
                "El snapshot anterior permanece intacto");
        check(result.card().rewardAvailable(), "La meta activa la recompensa");
        var movement = result.movement();
        check(movement.command().type() == LoyaltyOperation.ADD && movement.delta() == 2,
                "El historial distingue una suma");
        check(movement.previousBalance() == 8 && movement.resultingBalance() == 10,
                "Traza saldo previo y posterior");
        check(movement.tenantId() == 1 && movement.cardId() == 21
                && movement.clientId() == 31 && movement.actorId() == 12
                && movement.occurredAt().equals(NOW),
                "Traza tenant, tarjeta, cliente, actor y fecha");
        check(!result.replayed(), "Nueva operación solicita persistencia");
    }

    private static void validateCommand() {
        invalid(() -> LoyaltyCommand.add(UUID.randomUUID(), 0));
        invalid(() -> LoyaltyCommand.add(UUID.randomUUID(), -1));
        invalid(() -> LoyaltyCommand.correct(UUID.randomUUID(), 2, " "));
        invalid(() -> LoyaltyCommand.correct(UUID.randomUUID(), 0, "Error"));
        invalid(() -> LoyaltyCommand.correct(UUID.randomUUID(), -1, "Error"));
        invalid(() -> LoyaltyCommand.correct(UUID.randomUUID(), 1, "x".repeat(256)));
        invalid(() -> new LoyaltyCard(1, 21, 31, -1, 10, "Café", true, true, 0));
        invalid(() -> new LoyaltyCard(1, 21, 31, 0, 0, "Café", true, true, 0));
    }

    private static void rejectOverflowAndExcess() {
        rejected(LoyaltyException.Reason.LIMIT_EXCEEDED,
                () -> apply(card(9), EMPLOYEE, LoyaltyCommand.add(UUID.randomUUID(), 2)));
        rejected(LoyaltyException.Reason.LIMIT_EXCEEDED,
                () -> apply(card(10), ADMIN, LoyaltyCommand.add(UUID.randomUUID(), 1)));
        rejected(LoyaltyException.Reason.LIMIT_EXCEEDED,
                () -> apply(card(9), EMPLOYEE, LoyaltyCommand.add(UUID.randomUUID(), Integer.MAX_VALUE)));
    }

    private static void tenantAndRoleChecks() {
        var otherTenant = new LoyaltyContext(2, 11, LoyaltyRole.ADMIN, true, true);
        var superAdmin = new LoyaltyContext(1, 11, LoyaltyRole.SUPERADMIN, true, true);
        rejected(LoyaltyException.Reason.CROSS_TENANT,
                () -> apply(card(3), otherTenant, LoyaltyCommand.add(UUID.randomUUID(), 1)));
        rejected(LoyaltyException.Reason.ROLE_FORBIDDEN,
                () -> apply(card(3), superAdmin, LoyaltyCommand.add(UUID.randomUUID(), 1)));
        rejected(LoyaltyException.Reason.ROLE_FORBIDDEN,
                () -> apply(card(3), EMPLOYEE, LoyaltyCommand.correct(UUID.randomUUID(), 1, "Error")));
    }

    private static void activeAndSubscriptionChecks() {
        var clientInactive = new LoyaltyCard(1, 21, 31, 3, 10, "Café", false, true, 0);
        var cardInactive = new LoyaltyCard(1, 21, 31, 3, 10, "Café", true, false, 0);
        rejected(LoyaltyException.Reason.CLIENT_INACTIVE,
                () -> apply(clientInactive, ADMIN, LoyaltyCommand.add(UUID.randomUUID(), 1)));
        rejected(LoyaltyException.Reason.CARD_INACTIVE,
                () -> apply(cardInactive, ADMIN, LoyaltyCommand.add(UUID.randomUUID(), 1)));
        rejected(LoyaltyException.Reason.COMPANY_INACTIVE,
                () -> apply(card(3), new LoyaltyContext(1, 11, LoyaltyRole.ADMIN, false, true),
                        LoyaltyCommand.add(UUID.randomUUID(), 1)));
        rejected(LoyaltyException.Reason.SUBSCRIPTION_INACTIVE,
                () -> apply(card(3), new LoyaltyContext(1, 11, LoyaltyRole.ADMIN, true, false),
                        LoyaltyCommand.add(UUID.randomUUID(), 1)));
        rejected(LoyaltyException.Reason.SUBSCRIPTION_INACTIVE,
                () -> apply(card(10), new LoyaltyContext(1, 11, LoyaltyRole.ADMIN, true, false),
                        LoyaltyCommand.redeem(UUID.randomUUID())));
    }

    private static void correctionWithAudit() {
        var result = apply(card(4), ADMIN, LoyaltyCommand.correct(UUID.randomUUID(), 4, " Error de caja "));
        check(result.card().stamps() == 0, "Corrección admite exactamente el saldo");
        check(result.movement().delta() == -4
                        && result.movement().command().type() == LoyaltyOperation.CORRECTION
                        && result.movement().command().reason().equals("Error de caja"),
                "Corrección registra movimiento negativo y motivo");
        rejected(LoyaltyException.Reason.INSUFFICIENT_STAMPS,
                () -> apply(card(3), ADMIN, LoyaltyCommand.correct(UUID.randomUUID(), 4, "Error")));
    }

    private static void redemptionWithSnapshot() {
        var result = apply(card(10), EMPLOYEE, LoyaltyCommand.redeem(UUID.randomUUID()));
        check(result.card().stamps() == 0 && !result.card().rewardAvailable(),
                "Canje consume la meta y reinicia la elegibilidad");
        check(result.movement().command().type() == LoyaltyOperation.REDEMPTION
                        && result.movement().delta() == -10
                        && result.movement().rewardSnapshot().equals("Café"),
                "Canje guarda cantidad descontada y snapshot del premio");
        rejected(LoyaltyException.Reason.INSUFFICIENT_STAMPS,
                () -> apply(result.card(), EMPLOYEE, LoyaltyCommand.redeem(UUID.randomUUID())));
        rejected(LoyaltyException.Reason.INSUFFICIENT_STAMPS,
                () -> apply(card(9), ADMIN, LoyaltyCommand.redeem(UUID.randomUUID())));
    }

    private static void idempotencyAndCollision() {
        UUID key = UUID.randomUUID();
        var command = LoyaltyCommand.add(key, 2);
        var first = apply(card(4), EMPLOYEE, command);
        var next = apply(first.card(), EMPLOYEE, LoyaltyCommand.add(UUID.randomUUID(), 1));
        var replay = LoyaltyEngine.apply(next.card(), EMPLOYEE, command,
                Optional.of(first.movement()), NOW.plusSeconds(5));
        check(replay.replayed() && replay.card().stamps() == 7 && replay.card().version() == 2,
                "Repetición no vuelve a sumar ni revierte el snapshot actual");
        check(replay.movement().equals(first.movement()), "Repetición retorna exactamente el movimiento previo");
        rejected(LoyaltyException.Reason.IDEMPOTENCY_CONFLICT,
                () -> LoyaltyEngine.apply(next.card(), EMPLOYEE, LoyaltyCommand.add(key, 1),
                        Optional.of(first.movement()), NOW));
        rejected(LoyaltyException.Reason.IDEMPOTENCY_CONFLICT,
                () -> LoyaltyEngine.apply(next.card(), EMPLOYEE, LoyaltyCommand.redeem(key),
                        Optional.of(first.movement()), NOW));
        rejected(LoyaltyException.Reason.IDEMPOTENCY_CONFLICT,
                () -> LoyaltyEngine.apply(next.card(), ADMIN, command, Optional.of(first.movement()), NOW));
        rejected(LoyaltyException.Reason.INVALID_HISTORY,
                () -> LoyaltyEngine.apply(card(4), EMPLOYEE, command, Optional.of(first.movement()), NOW));
        var otherCard = new LoyaltyCard(1, 99, 31, 7, 10, "Café", true, true, 2);
        rejected(LoyaltyException.Reason.INVALID_HISTORY,
                () -> LoyaltyEngine.apply(otherCard, EMPLOYEE, command, Optional.of(first.movement()), NOW));
        rejected(LoyaltyException.Reason.CROSS_TENANT,
                () -> LoyaltyEngine.apply(next.card(), new LoyaltyContext(2, 12, LoyaltyRole.EMPLOYEE, true, true),
                        command, Optional.of(first.movement()), NOW));
    }

    private static void rejectInvalidHistoricalBalance() {
        // La política de negocio para reducir la meta está pendiente.
        // El adaptador deberá bloquear esa modificación si rompe este invariante.
        invalid(() -> new LoyaltyCard(1, 21, 31, 12, 10, "Café", true, true, 0));
    }

    private static void rejectPartialRedemptionMovement() {
        invalid(() -> new LoyaltyMovement(1, 21, 31, 12,
                LoyaltyCommand.redeem(UUID.randomUUID()), -5, 10, 5, "Café", NOW, 0, 1));
    }

    private static void unicodeTextLimits() {
        var emoji = "🎁";
        var acceptable = emoji.repeat(128);
        var atLimit = emoji.repeat(255);
        var tooLong = emoji.repeat(256);
        var rewardCard = new LoyaltyCard(1, 21, 31, 10, 10, acceptable, true, true, 0);
        check(apply(rewardCard, EMPLOYEE, LoyaltyCommand.redeem(UUID.randomUUID()))
                        .movement().rewardSnapshot().equals(acceptable),
                "128 emojis son 128 puntos Unicode, incluso al capturar el premio");
        var maxRewardCard = new LoyaltyCard(1, 21, 31, 10, 10, atLimit, true, true, 0);
        check(apply(maxRewardCard, EMPLOYEE, LoyaltyCommand.redeem(UUID.randomUUID()))
                        .movement().rewardSnapshot().equals(atLimit),
                "Premio y snapshot admiten 255 puntos Unicode");
        check(LoyaltyCommand.correct(UUID.randomUUID(), 1, acceptable).reason().equals(acceptable),
                "Motivo admite 128 emojis");
        check(LoyaltyCommand.correct(UUID.randomUUID(), 1, atLimit).reason().equals(atLimit),
                "Motivo admite 255 puntos Unicode");
        invalid(() -> new LoyaltyCard(1, 21, 31, 10, 10, tooLong, true, true, 0));
        invalid(() -> LoyaltyCommand.correct(UUID.randomUUID(), 1, tooLong));
        invalid(() -> new LoyaltyMovement(1, 21, 31, 12,
                LoyaltyCommand.redeem(UUID.randomUUID()), -10, 10, 0, tooLong, NOW, 0, 1));
    }

    private static void rejectReplaySnapshotMismatch() {
        var first = apply(card(4), EMPLOYEE, LoyaltyCommand.add(UUID.randomUUID(), 2));
        var corrupt = new LoyaltyCard(1, 21, 31, 7, 10, "Café", true, true, 1);
        invalid(() -> new LoyaltyResult(corrupt, first.movement(), true));
    }

    private static void invalid(Runnable operation) {
        try {
            operation.run();
        } catch (IllegalArgumentException expected) {
            checks++;
            return;
        }
        throw new AssertionError("Se esperaba IllegalArgumentException");
    }

    private static void rejected(LoyaltyException.Reason reason, Runnable operation) {
        try {
            operation.run();
        } catch (LoyaltyException expected) {
            check(expected.reason() == reason, "Motivo esperado " + reason + ", obtenido " + expected.reason());
            return;
        }
        throw new AssertionError("Se esperaba rechazo " + reason);
    }

    private static void check(boolean condition, String label) {
        if (!condition) throw new AssertionError(label);
        checks++;
    }
}
