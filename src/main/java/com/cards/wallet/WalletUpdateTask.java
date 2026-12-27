package com.cards.wallet;

import java.time.Instant;
import java.util.Objects;

/**
 * Immutable retry policy for the outbound Wallet update queue (RF-16/RNF-04).
 *
 * The persistence adapter must insert a pending task in the same transaction as
 * the card/design mutation, enforce a unique key, and atomically claim due tasks.
 * Content revision is monotonic across balance AND design changes, not merely
 * the loyalty balance version. The dispatcher must serialize updates by
 * (companyId, cardId, platform), re-read the latest revision in that serialized
 * context, and retire stale tasks only after verifying a newer task is durable.
 * A per-task claim alone does not prevent out-of-order provider calls.
 * This model does not perform scheduling, guarantee delivery, or replace
 * database/worker concurrency controls.
 */
public record WalletUpdateTask(Key key, State state, int attempts, Instant nextAttemptAt) {
    private static final long MAX_DELAY_SECONDS = 300;

    public enum Platform { APPLE, GOOGLE }
    public enum State { PENDING, SUCCEEDED, PERMANENT_FAILURE, SUPERSEDED }

    /** A deterministic deduplication identity, scoped to tenant and provider. */
    public record Key(long companyId, long cardId, long revision, Platform platform) {
        public Key {
            if (companyId <= 0 || cardId <= 0 || revision < 0) {
                throw new IllegalArgumentException("Invalid company, card or revision");
            }
            Objects.requireNonNull(platform, "platform");
        }
    }

    public WalletUpdateTask {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(state, "state");
        if (attempts < 0) throw new IllegalArgumentException("Attempts must not be negative");
        if (state == State.PENDING) {
            Objects.requireNonNull(nextAttemptAt, "nextAttemptAt");
        } else if (nextAttemptAt != null || (state != State.SUPERSEDED && attempts < 1)) {
            throw new IllegalArgumentException("Invalid terminal task");
        }
    }

    public static WalletUpdateTask pending(Key key, Instant now) {
        return new WalletUpdateTask(key, State.PENDING, 0, Objects.requireNonNull(now, "now"));
    }

    public boolean isDue(Instant now) {
        Objects.requireNonNull(now, "now");
        return state == State.PENDING && !now.isBefore(nextAttemptAt);
    }

    /** A retryable failure leaves the task pending with capped exponential backoff. */
    public WalletUpdateTask transientFailure(Instant now) {
        requireDue(now);
        long delay = Math.min(MAX_DELAY_SECONDS, 2L << Math.min(attempts, 8));
        return new WalletUpdateTask(key, State.PENDING, Math.addExact(attempts, 1), now.plusSeconds(delay));
    }

    /**
     * Retire a stale pending job without a provider call. The adapter guarantees
     * that the supplied revision is for this same company/card/platform and
     * that its newer task has already been committed durably.
     */
    public WalletUpdateTask supersedeIfNewerQueued(long durablyQueuedRevision) {
        if (durablyQueuedRevision < key.revision()) {
            throw new IllegalArgumentException("Durable content revision cannot go backwards");
        }
        if (state != State.PENDING || durablyQueuedRevision == key.revision()) return this;
        return new WalletUpdateTask(key, State.SUPERSEDED, attempts, null);
    }

    public WalletUpdateTask success(Instant now) {
        requireDue(now);
        return new WalletUpdateTask(key, State.SUCCEEDED, Math.addExact(attempts, 1), null);
    }

    /** A confirmed non-retryable provider rejection requires manual reconciliation. */
    public WalletUpdateTask permanentFailure(Instant now) {
        requireDue(now);
        return new WalletUpdateTask(key, State.PERMANENT_FAILURE, Math.addExact(attempts, 1), null);
    }

    private void requireDue(Instant now) {
        if (!isDue(now)) throw new IllegalStateException("Wallet update is not eligible for dispatch");
    }
}
