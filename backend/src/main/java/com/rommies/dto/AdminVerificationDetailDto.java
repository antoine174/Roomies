package com.rommies.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.rommies.dto.VerificationStatusDto.VerificationState;
import com.rommies.enums.VerificationGestureType;

import java.time.Instant;
import java.util.List;

/**
 * Admin inspection detail for a lister verification submission with ephemeral signed preview URLs.
 * Intentionally omits raw Cloudinary public IDs.
 */
public record AdminVerificationDetailDto(
        Long userId,
        String username,
        String email,
        @JsonProperty("isVerified") boolean isVerified,
        VerificationState verificationStatus,
        String govIdUrl,
        List<GesturePreviewDto> gestures
) {
    public record GesturePreviewDto(
            VerificationGestureType gestureType,
            String imageUrl,
            Instant uploadedAt
    ) {
    }
}
