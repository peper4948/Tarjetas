package com.cards.carddesign;

/**
 * Result of previewing a design edit. This model deliberately never changes
 * persisted cards, their earned stamps, or their current goal.
 */
public record CardDesignChangePreview(
        CardDesign current,
        CardDesign proposed,
        CardPopulation population
) {
    public CardDesignChangePreview {
        if (current == null || proposed == null || population == null) {
            throw new IllegalArgumentException("Current design, proposed design, and card population are required");
        }
        if (current.companyId() != proposed.companyId() || current.companyId() != population.companyId()) {
            throw new IllegalArgumentException("Design changes must remain within one company");
        }
    }

    public long affectedCardCount() {
        return current.equals(proposed) ? 0 : population.cardCount();
    }

    public boolean goalChanged() {
        return current.stampGoal() != proposed.stampGoal();
    }

    public boolean requiresConfirmation() {
        return goalChanged();
    }

    /**
     * An automatic goal reduction below earned stamps conflicts with existing
     * requirements. Saving must remain blocked until the business defines a
     * preservation policy; confirmation alone is not an authorization to
     * discard or consume stamps.
     */
    public boolean hasBalanceConflict() {
        return goalChanged() && proposed.stampGoal() < population.highestStampBalance();
    }
}
