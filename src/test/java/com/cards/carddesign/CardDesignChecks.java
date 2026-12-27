package com.cards.carddesign;

import java.util.Objects;

/**
 * Executable domain regression checks; no framework or database required.
 * Run using javac/java, or through CardDesignTest under Maven.
 */
public final class CardDesignChecks {
    private int passed;

    public static void main(String[] args) {
        int count = runAll();
        System.out.println("Card design checks passed: " + count);
    }

    public static int runAll() {
        CardDesignChecks checks = new CardDesignChecks();
        checks.validDesignAndOptionalFields();
        checks.invalidDesignFieldsAndSqlLimits();
        checks.imageMetadataValidation();
        checks.previewIsPureAndTenantScoped();
        checks.goalChangeAndBalanceConflict();
        return checks.passed;
    }

    private void validDesignAndOptionalFields() {
        CardDesign design = create(1, "  Tres Regalos  ", "#a1b2c3", "#ffffff",
                "images/background.png", "images/logo.jpg", 10, "Términos", "  Premio  ");
        equal(1L, design.companyId(), "positive company");
        equal("Tres Regalos", design.programName(), "program name normalized");
        equal("#A1B2C3", design.backgroundColor(), "background color normalized");
        equal("#FFFFFF", design.textColor(), "text color normalized");
        equal("Premio", design.reward(), "prize normalized");
        equal(10, design.stampGoal(), "positive goal");
        equal("images/background.png", design.backgroundImageReference(), "background reference retained");
        equal("images/logo.jpg", design.logoReference(), "logo reference retained");
        equal("Términos", design.reverseText(), "reverse text retained");
        CardDesign optional = simple(1, 1);
        equal(null, optional.logoReference(), "logo optional");
        equal(null, optional.backgroundImageReference(), "background optional");
        equal(null, optional.reverseText(), "reverse text optional");
        equal(1, optional.stampGoal(), "minimum valid goal");
    }

    private void invalidDesignFieldsAndSqlLimits() {
        rejects(() -> simple(0, 10), "zero company");
        rejects(() -> simple(-1, 10), "negative company");
        rejects(() -> simple(1, 0), "zero goal");
        rejects(() -> simple(1, -3), "negative goal");
        rejects(() -> create(1, " ", "#000000", "#FFFFFF", null, null, 10, null, "Premio"), "blank name");
        rejects(() -> create(1, null, "#000000", "#FFFFFF", null, null, 10, null, "Premio"), "missing name");
        rejects(() -> create(1, "Club", "#000000", "#FFFFFF", null, null, 10, null, " "), "blank prize");
        rejects(() -> create(1, "Club", "#000000", "#FFFFFF", null, null, 10, null, null), "missing prize");
        rejects(() -> create(1, "Club", "#ABC", "#FFFFFF", null, null, 10, null, "Premio"), "short hex");
        rejects(() -> create(1, "Club", "#ABCDEF", "#FFFFFX", null, null, 10, null, "Premio"), "non-hex color");
        rejects(() -> create(1, "Club", null, "#FFFFFF", null, null, 10, null, "Premio"), "missing color");
        rejects(() -> create(1, "Club", "#ABCDEF", "white", null, null, 10, null, "Premio"), "named color");

        CardDesign limits = create(1, "a".repeat(255), "#000000", "#FFFFFF",
                "a".repeat(2048), "b".repeat(2048), 10, "a".repeat(65_535), "b".repeat(255));
        equal(255, limits.programName().length(), "name boundary");
        equal(255, limits.reward().length(), "prize boundary");
        equal(2048, limits.backgroundImageReference().length(), "reference boundary");
        equal(2048, limits.logoReference().length(), "logo boundary");
        equal(65_535, limits.reverseText().length(), "reverse text boundary");
        rejects(() -> create(1, "a".repeat(256), "#000000", "#FFFFFF", null, null, 10, null, "Premio"),
                "name length");
        rejects(() -> create(1, "Club", "#000000", "#FFFFFF", null, null, 10, null, "a".repeat(256)),
                "prize length");
        rejects(() -> create(1, "Club", "#000000", "#FFFFFF", "a".repeat(2049), null, 10, null, "Premio"),
                "background reference length");
        rejects(() -> create(1, "Club", "#000000", "#FFFFFF", null, "a".repeat(2049), 10, null, "Premio"),
                "logo reference length");
        rejects(() -> create(1, "Club", "#000000", "#FFFFFF", null, null, 10, "a".repeat(65_536), "Premio"),
                "reverse text byte limit");
        rejects(() -> create(1, "Club", "#000000", "#FFFFFF", null, null, 10, "é".repeat(32_768), "Premio"),
                "multibyte reverse text byte limit");
    }

    private void imageMetadataValidation() {
        equal("image/png", new CardImageMetadata("image/png", 1).mediaType(), "PNG");
        equal("image/jpeg", new CardImageMetadata("IMAGE/JPEG", 2_000_000).mediaType(), "JPEG boundary");
        equal(2_000_000L, CardImageMetadata.MAX_SIZE_BYTES, "2 MB expressed in decimal bytes");
        rejects(() -> new CardImageMetadata("image/gif", 100), "unsupported media type");
        rejects(() -> new CardImageMetadata("image/svg+xml", 100), "SVG rejected");
        rejects(() -> new CardImageMetadata(null, 100), "missing media type");
        rejects(() -> new CardImageMetadata("image/png", 0), "empty file");
        rejects(() -> new CardImageMetadata("image/png", -1), "negative length");
        rejects(() -> new CardImageMetadata("image/png", CardImageMetadata.MAX_SIZE_BYTES + 1),
                "file exceeding limit");
    }

    private void previewIsPureAndTenantScoped() {
        CardDesign current = simple(11, 10);
        CardDesign proposed = create(11, "Club", "#123456", "#FFFFFF", null,
                "logo.png", 10, "Reglas", "Premio");
        CardPopulation cards = new CardPopulation(11, 8, 6);

        CardDesignChangePreview preview = current.previewChange(proposed, cards);
        equal(current, preview.current(), "current design retained");
        equal(proposed, preview.proposed(), "proposed design available for visual preview");
        equal(8L, preview.affectedCardCount(), "cards impacted by visual edits");
        check(!preview.goalChanged(), "visual edit does not change goal");
        check(!preview.requiresConfirmation(), "visual preview needs no goal confirmation");
        check(!preview.hasBalanceConflict(), "visual edit does not introduce goal conflict");
        equal("#000000", current.backgroundColor(), "preview does not mutate current");
        equal(6, cards.highestStampBalance(), "preview does not mutate existing balance statistics");

        CardDesignChangePreview noChange = current.previewChange(current, cards);
        equal(0L, noChange.affectedCardCount(), "no-op affects no cards");

        rejects(() -> current.previewChange(simple(12, 10), cards), "cross-tenant design");
        rejects(() -> current.previewChange(proposed, new CardPopulation(12, 8, 6)), "cross-tenant snapshot");
        rejects(() -> current.previewChange(null, cards), "missing proposed design");
        rejects(() -> current.previewChange(proposed, null), "missing snapshot");
        rejects(() -> new CardPopulation(0, 1, 0), "invalid population company");
        rejects(() -> new CardPopulation(11, -1, 0), "negative card count");
        rejects(() -> new CardPopulation(11, 2, -1), "negative stamp balance");
        rejects(() -> new CardPopulation(11, 0, 1), "inconsistent empty snapshot");
    }

    private void goalChangeAndBalanceConflict() {
        CardDesign current = simple(1, 10);
        CardPopulation cards = new CardPopulation(1, 12, 8);
        CardDesignChangePreview increase = current.previewChange(simple(1, 15), cards);
        check(increase.goalChanged(), "increasing goal is a goal change");
        check(increase.requiresConfirmation(), "goal increase requires confirmation");
        equal(12L, increase.affectedCardCount(), "affected cards preview");
        check(!increase.hasBalanceConflict(), "goal increase keeps existing stamps");

        CardDesignChangePreview equalToMax = current.previewChange(simple(1, 8), cards);
        check(equalToMax.requiresConfirmation(), "goal reduction requests confirmation");
        check(!equalToMax.hasBalanceConflict(), "new goal may equal max earned balance");

        CardDesignChangePreview belowMax = current.previewChange(simple(1, 5), cards);
        check(belowMax.requiresConfirmation(), "conflicting reduction requests confirmation");
        check(belowMax.hasBalanceConflict(), "lowering goal below earned balance is a policy conflict");
        equal(8, belowMax.population().highestStampBalance(), "earned balances preserved");
        equal(10, current.stampGoal(), "preview does not automatically save conflicting goal");

        CardDesignChangePreview withoutCards =
                current.previewChange(simple(1, 5), new CardPopulation(1, 0, 0));
        equal(0L, withoutCards.affectedCardCount(), "no affected cards in empty program");
        check(withoutCards.requiresConfirmation(), "all goal changes explicitly confirmed");
        check(!withoutCards.hasBalanceConflict(), "no balance conflict in empty program");
    }

    private static CardDesign simple(long companyId, int goal) {
        return create(companyId, "Club", "#000000", "#FFFFFF", null, null, goal, null, "Premio");
    }

    private static CardDesign create(long companyId, String name, String background, String text,
                                     String image, String logo, int goal, String reverse, String prize) {
        return new CardDesign(companyId, name, background, text, image, logo, goal, reverse, prize);
    }

    private void check(boolean condition, String scenario) {
        if (!condition) {
            throw new AssertionError(scenario);
        }
        passed++;
    }

    private void equal(Object expected, Object actual, String scenario) {
        check(Objects.equals(expected, actual), scenario + ": expected " + expected + ", actual " + actual);
    }

    private void rejects(Runnable action, String scenario) {
        try {
            action.run();
        } catch (IllegalArgumentException expected) {
            passed++;
            return;
        }
        throw new AssertionError("Expected validation rejection: " + scenario);
    }
}
