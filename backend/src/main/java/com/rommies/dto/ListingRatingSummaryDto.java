package com.rommies.dto;

public record ListingRatingSummaryDto(
        Long listingId,
        Double averageRating,
        long ratingCount
) {
}
