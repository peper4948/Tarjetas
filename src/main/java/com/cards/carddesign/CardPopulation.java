package com.cards.carddesign;

/**
 * Tenant-scoped snapshot of cards that would receive the proposed design.
 * The application must calculate these statistics from its own repository,
 * not from inputs supplied by a client. Revalidate the snapshot atomically
 * immediately before persisting a design change.
 */
public record CardPopulation(long companyId, long cardCount, int highestStampBalance) {

    public CardPopulation {
        if (companyId <= 0) {
            throw new IllegalArgumentException("Company ID must be positive");
        }
        if (cardCount < 0 || highestStampBalance < 0) {
            throw new IllegalArgumentException("Population statistics must be nonnegative");
        }
        if (cardCount == 0 && highestStampBalance != 0) {
            throw new IllegalArgumentException("An empty population cannot have earned stamps");
        }
    }
}
