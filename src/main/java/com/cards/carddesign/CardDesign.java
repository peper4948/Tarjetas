package com.cards.carddesign;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Immutable, validated design shared by a company's loyalty cards.
 *
 * References are opaque identifiers returned by a trusted image-storage adapter,
 * not arbitrary URLs that this domain should fetch or serve. Creating a design
 * or preview does not upload files, change balances, or persist the design.
 */
public record CardDesign(
        long companyId,
        String programName,
        String backgroundColor,
        String textColor,
        String backgroundImageReference,
        String logoReference,
        int stampGoal,
        String reverseText,
        String reward
) {
    private static final int LABEL_MAX_CHARS = 255;
    private static final int IMAGE_REFERENCE_MAX_CHARS = 2048;
    // Capacity of MySQL TEXT, measured in encoded bytes rather than Java characters.
    private static final int REVERSE_TEXT_MAX_BYTES = 65_535;
    private static final Pattern HEX_COLOR = Pattern.compile("#[0-9a-fA-F]{6}");

    public CardDesign {
        if (companyId <= 0) {
            throw new IllegalArgumentException("Company ID must be positive");
        }
        programName = requiredLabel(programName, "Program name");
        reward = requiredLabel(reward, "Reward");
        backgroundColor = normalizeColor(backgroundColor, "Background color");
        textColor = normalizeColor(textColor, "Text color");
        if (stampGoal <= 0) {
            throw new IllegalArgumentException("Stamp goal must be a positive integer");
        }
        backgroundImageReference = imageReference(backgroundImageReference, "Background image reference");
        logoReference = imageReference(logoReference, "Logo reference");
        if (reverseText != null && reverseText.getBytes(StandardCharsets.UTF_8).length > REVERSE_TEXT_MAX_BYTES) {
            throw new IllegalArgumentException("Reverse text exceeds SQL TEXT capacity");
        }
    }

    /**
     * Build a dry-run preview using a server-derived population snapshot.
     * No mutation or I/O occurs. Applying a design to storage is a separate use case.
     */
    public CardDesignChangePreview previewChange(CardDesign proposed, CardPopulation population) {
        return new CardDesignChangePreview(this, proposed, population);
    }

    private static String requiredLabel(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        String normalized = value.strip();
        requireMaxCharacters(normalized, LABEL_MAX_CHARS, field);
        return normalized;
    }

    private static String normalizeColor(String value, String field) {
        if (value == null || !HEX_COLOR.matcher(value).matches()) {
            throw new IllegalArgumentException(field + " must use #RRGGBB format");
        }
        return value.toUpperCase(Locale.ROOT);
    }

    private static String imageReference(String value, String field) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.strip();
        requireMaxCharacters(normalized, IMAGE_REFERENCE_MAX_CHARS, field);
        return normalized;
    }

    private static void requireMaxCharacters(String value, int maximum, String field) {
        if (value.codePointCount(0, value.length()) > maximum) {
            throw new IllegalArgumentException(field + " may contain at most " + maximum + " characters");
        }
    }
}
