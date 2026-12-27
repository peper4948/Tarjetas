package com.cards.wallet;

import java.time.Duration;
import java.time.Instant;

/** Dependency-free checks for the Wallet retry policy (RF-16/RNF-04). */
public final class WalletChecks {
    private static int checks;

    private WalletChecks() {}

    public static void main(String[] args) {
        checks = 0;
        Instant now = Instant.parse("2026-12-27T18:00:00Z");
        WalletUpdateTask.Key key = new WalletUpdateTask.Key(10, 42, 0, WalletUpdateTask.Platform.GOOGLE);
        WalletUpdateTask pending = WalletUpdateTask.pending(key, now);

        verify(pending.isDue(now), "initial dispatch eligible immediately");
        verify(!pending.isDue(now.minusSeconds(1)), "no dispatch before scheduling time");
        verify(pending.attempts() == 0, "no attempts before dispatch");

        expect(IllegalArgumentException.class, () -> new WalletUpdateTask.Key(0, 42, 0, WalletUpdateTask.Platform.GOOGLE));
        expect(IllegalArgumentException.class, () -> new WalletUpdateTask.Key(10, 0, 0, WalletUpdateTask.Platform.GOOGLE));
        expect(IllegalArgumentException.class, () -> new WalletUpdateTask.Key(10, 42, -1, WalletUpdateTask.Platform.GOOGLE));
        verify(!key.equals(new WalletUpdateTask.Key(11, 42, 0, WalletUpdateTask.Platform.GOOGLE)), "company is part of deduplication key");
        verify(!key.equals(new WalletUpdateTask.Key(10, 42, 1, WalletUpdateTask.Platform.GOOGLE)), "revision is part of key");
        verify(!key.equals(new WalletUpdateTask.Key(10, 42, 0, WalletUpdateTask.Platform.APPLE)), "provider is part of key");

        WalletUpdateTask retry = pending.transientFailure(now);
        verify(retry.state() == WalletUpdateTask.State.PENDING, "transient failure remains pending");
        verify(retry.attempts() == 1, "failed attempt is counted");
        verify(Duration.between(now, retry.nextAttemptAt()).equals(Duration.ofSeconds(2)), "first retry uses two seconds");
        verify(!retry.isDue(now), "retry cannot dispatch early");
        expect(IllegalStateException.class, () -> retry.transientFailure(now));
        verify(retry.isDue(retry.nextAttemptAt()), "retry becomes eligible");

        WalletUpdateTask repeatedlyFailing = retry;
        for (int i = 0; i < 12; i++) {
            Instant scheduled = repeatedlyFailing.nextAttemptAt();
            repeatedlyFailing = repeatedlyFailing.transientFailure(scheduled);
            verify(Duration.between(scheduled, repeatedlyFailing.nextAttemptAt()).compareTo(Duration.ofMinutes(5)) <= 0,
                    "backoff capped at five minutes");
        }
        verify(repeatedlyFailing.attempts() == 13, "transient failures counted accurately");

        verify(pending.supersedeIfNewerQueued(0).equals(pending), "same revision remains eligible");
        expect(IllegalArgumentException.class, () -> pending.supersedeIfNewerQueued(-1));
        WalletUpdateTask stale = pending.supersedeIfNewerQueued(1);
        verify(stale.state() == WalletUpdateTask.State.SUPERSEDED && stale.attempts() == 0,
                "obsolete task is retired without dispatch");
        verify(!stale.isDue(now.plusSeconds(10_000)), "superseded tasks never dispatch");
        expect(IllegalStateException.class, () -> stale.success(now));
        verify(retry.supersedeIfNewerQueued(2).attempts() == retry.attempts(), "superseding preserves attempt history");

        WalletUpdateTask complete = retry.success(retry.nextAttemptAt());
        verify(complete.state() == WalletUpdateTask.State.SUCCEEDED, "successful delivery becomes terminal");
        verify(complete.attempts() == 2, "successful attempt counted");
        verify(!complete.isDue(now.plusSeconds(10_000)), "successful task is not eligible again");
        expect(IllegalStateException.class, () -> complete.success(now.plusSeconds(10_000)));

        WalletUpdateTask permanent = pending.permanentFailure(now);
        verify(permanent.state() == WalletUpdateTask.State.PERMANENT_FAILURE, "permanent rejection recorded");
        verify(!permanent.isDue(now.plusSeconds(10_000)), "permanent rejection is not retried automatically");
        expect(IllegalStateException.class, () -> permanent.transientFailure(now.plusSeconds(10_000)));
        verify(pending.state() == WalletUpdateTask.State.PENDING && pending.attempts() == 0, "original task remains immutable");
        System.out.println("WalletChecks: PASS (" + checks + " checks)");
    }

    private static void verify(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    private static void expect(Class<? extends Throwable> type, Runnable action) {
        checks++;
        try {
            action.run();
        } catch (Throwable error) {
            if (type.isInstance(error)) return;
            throw new AssertionError("Expected " + type.getSimpleName() + ", got " + error, error);
        }
        throw new AssertionError("Expected " + type.getSimpleName());
    }
}
