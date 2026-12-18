package com.rommies.dto;

public record MyListingRatingDto(
        Long listingId,
        boolean canRate,
        Integer userRating
) {
}
