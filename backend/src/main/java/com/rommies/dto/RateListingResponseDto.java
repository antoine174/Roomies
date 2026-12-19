package com.rommies.dto;

public record RateListingResponseDto(
        Long listingId,
        Integer userRating,
        Double averageRating,
        long ratingCount
) {
}
