package com.rommies.dto;

import com.rommies.enums.GenderRestriction;
import com.rommies.enums.ListingType;

import java.math.BigDecimal;
import java.time.LocalDate;

public record MapListingDto(
        Long id,
        String title,
        BigDecimal latitude,
        BigDecimal longitude,
        String addressDetails,
        BigDecimal price,
        Integer capacity,
        Integer beds,
        Integer availableSpots,
        boolean available,
        LocalDate availableFrom,
        ListingType type,
        GenderRestriction genderRestriction,
        Long areaId,
        String areaName,
        String governateName,
        String coverPublicId,
        String coverUrl,
        Double distanceKm,
        Long listerId,
        Double averageRating,
        long ratingCount
) {}
