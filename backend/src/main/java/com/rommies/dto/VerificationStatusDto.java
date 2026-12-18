package com.rommies.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.rommies.enums.VerificationGestureType;

import java.util.List;

/**
 * Safe verification status response — intentionally omits raw Cloudinary public IDs and URLs.
 */
public record VerificationStatusDto(
        @JsonProperty("isVerified") boolean isVerified,
        boolean hasGovId,
        List<VerificationGestureType> uploadedGestures,
        List<VerificationGestureType> requiredGestures,
        VerificationState verificationStatus
) {
    public enum VerificationState {
        UNSUBMITTED,
        PENDING_REVIEW,
        VERIFIED
    }
}
