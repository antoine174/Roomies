package com.rommies.dto;

import com.rommies.dto.VerificationStatusDto.VerificationState;
import com.rommies.enums.VerificationGestureType;

import java.time.Instant;
import java.util.List;

/**
 * Admin review queue row for a lister identity verification submission.
 * Intentionally omits raw Cloudinary public IDs and signed URLs.
 */
public record AdminVerificationSummaryDto(
        Long userId,
        String username,
        String email,
        boolean hasGovId,
        List<VerificationGestureType> uploadedGestures,
        List<VerificationGestureType> requiredGestures,
        Instant submittedAt,
        VerificationState verificationStatus
) {
}
