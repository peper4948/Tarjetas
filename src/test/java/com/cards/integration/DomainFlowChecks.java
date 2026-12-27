package com.cards.integration;

import com.cards.billing.BillingPolicy;
import com.cards.billing.Periodicity;
import com.cards.billing.Subscription;
import com.cards.carddesign.CardDesign;
import com.cards.carddesign.CardPopulation;
import com.cards.loyalty.LoyaltyCard;
import com.cards.loyalty.LoyaltyCommand;
import com.cards.loyalty.LoyaltyContext;
import com.cards.loyalty.LoyaltyEngine;
import com.cards.loyalty.LoyaltyException;
import com.cards.loyalty.LoyaltyRole;
import com.cards.wallet.WalletUpdateTask;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Cross-module regression. Simulates the server-side composition with pure
 * domain objects; it is not a database, security, provider or HTTP test.
 */
public final class DomainFlowChecks {
    private static int checks;
    private DomainFlowChecks() {}

    public static void main(String[] args) {
        checks = 0;
        long tenant = 17;
        LocalDate start = LocalDate.of(2027, 1, 1);
        Instant now = Instant.parse("2027-01-15T12:00:00Z");
        var cadence = new Periodicity(1, "Mensual", 1, new BigDecimal("100.00"), true);
        Subscription subscription = BillingPolicy.createSubscription(1, tenant, cadence, start, start, List.of());
        var design = new CardDesign(tenant, "Programa demo", "#FFFFFF", "#000000",
                null, null, 3, null, "Premio demo");
        var card = new LoyaltyCard(tenant, 33, 41, 0, design.stampGoal(), design.reward(), true, true, 0);
        boolean active = BillingPolicy.activeSubscriptionOn(tenant, start.plusDays(14), List.of(subscription)).isPresent();
        var employee = new LoyaltyContext(tenant, 51, LoyaltyRole.EMPLOYEE, true, active);
        var admin = new LoyaltyContext(tenant, 52, LoyaltyRole.ADMIN, true, active);
        verify(active, "subscription enables loyalty operations");

        var added = LoyaltyEngine.apply(card, employee, LoyaltyCommand.add(UUID.randomUUID(), 2),
                Optional.empty(), now);
        verify(added.card().stamps() == 2 && added.card().version() == 1, "grant updates balance and revision");
        var replay = LoyaltyEngine.apply(added.card(), employee, added.movement().command(),
                Optional.of(added.movement()), now.plusSeconds(1));
        verify(replay.replayed() && replay.card().equals(added.card()), "duplicate delivery changes nothing");
        var walletTask = WalletUpdateTask.pending(new WalletUpdateTask.Key(
                added.card().tenantId(), added.card().cardId(), added.card().version(),
                WalletUpdateTask.Platform.GOOGLE), now);
        verify(walletTask.key().revision() == added.card().version() && walletTask.isDue(now),
                "card revision becomes a due Wallet task");
        var retry = walletTask.transientFailure(now);
        verify(retry.isDue(retry.nextAttemptAt()) && added.card().stamps() == 2,
                "provider failure does not alter stored-domain balance");

        var changed = new CardDesign(tenant, "Programa demo", "#FFFFFF", "#000000",
                null, null, 1, null, "Premio demo");
        var preview = design.previewChange(changed, new CardPopulation(tenant, 1, added.card().stamps()));
        verify(preview.requiresConfirmation() && preview.hasBalanceConflict(), "incompatible goal change needs a decision");

        var corrected = LoyaltyEngine.apply(added.card(), admin,
                LoyaltyCommand.correct(UUID.randomUUID(), 1, "Error de caja"), Optional.empty(), now.plusSeconds(2));
        verify(corrected.card().stamps() == 1 && corrected.movement().delta() == -1, "audited correction");
        var goal = LoyaltyEngine.apply(corrected.card(), employee, LoyaltyCommand.add(UUID.randomUUID(), 2),
                Optional.empty(), now.plusSeconds(3));
        verify(goal.card().rewardAvailable(), "reach configured goal");
        var redeemed = LoyaltyEngine.apply(goal.card(), employee, LoyaltyCommand.redeem(UUID.randomUUID()),
                Optional.empty(), now.plusSeconds(4));
        verify(redeemed.card().stamps() == 0 && redeemed.movement().rewardSnapshot().equals(design.reward()),
                "redemption consumes configured goal and preserves reward");

        boolean expired = BillingPolicy.activeSubscriptionOn(tenant, subscription.endsBefore(), List.of(subscription)).isEmpty();
        verify(expired, "no active subscription on exclusive end");
        var expiredContext = new LoyaltyContext(tenant, 51, LoyaltyRole.EMPLOYEE, true, !expired);
        reject(LoyaltyException.Reason.SUBSCRIPTION_INACTIVE, () ->
                LoyaltyEngine.apply(redeemed.card(), expiredContext, LoyaltyCommand.add(UUID.randomUUID(), 1),
                        Optional.empty(), now.plusSeconds(5)));
        var foreignContext = new LoyaltyContext(tenant + 1, 51, LoyaltyRole.ADMIN, true, true);
        reject(LoyaltyException.Reason.CROSS_TENANT, () ->
                LoyaltyEngine.apply(redeemed.card(), foreignContext, LoyaltyCommand.add(UUID.randomUUID(), 1),
                        Optional.empty(), now.plusSeconds(5)));
        System.out.println("DomainFlowChecks: PASS (" + checks + " checks)");
    }

    private static void verify(boolean condition, String label) {
        checks++;
        if (!condition) throw new AssertionError(label);
    }

    private static void reject(LoyaltyException.Reason expected, Runnable action) {
        checks++;
        try {
            action.run();
        } catch (LoyaltyException ex) {
            if (ex.reason() == expected) return;
            throw new AssertionError("Expected " + expected + ", got " + ex.reason(), ex);
        }
        throw new AssertionError("Expected rejection " + expected);
    }
}
