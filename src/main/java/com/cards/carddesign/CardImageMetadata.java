package com.cards.carddesign;

import java.util.Locale;

/**
 * RF-08 preliminary validation of declared upload metadata. It is NOT proof
 * that the file contains a genuine PNG/JPEG. The upload adapter must also
 * enforce actual bytes read, inspect file signatures, decode safely, and
 * provide the trusted storage reference only after successful validation.
 */
public record CardImageMetadata(String mediaType, long sizeBytes) {

    // RF-08 says "2 MB" and does not specify MiB. Use the conservative decimal limit.
    public static final long MAX_SIZE_BYTES = 2_000_000L;

    public CardImageMetadata {
        if (mediaType == null) {
            throw new IllegalArgumentException("Image media type is required");
        }
        mediaType = mediaType.strip().toLowerCase(Locale.ROOT);
        if (!mediaType.equals("image/png") && !mediaType.equals("image/jpeg")) {
            throw new IllegalArgumentException("Only PNG and JPEG images are accepted");
        }
        if (sizeBytes <= 0 || sizeBytes > MAX_SIZE_BYTES) {
            throw new IllegalArgumentException("Image size must be between 1 and 2000000 bytes");
        }
    }
}
