package com.rommies.dto;

import com.rommies.enums.GenderRestriction;
import com.rommies.enums.ListingType;
import java.math.BigDecimal;
import java.time.LocalDate;

// service to client
public record ListingCardDto(
        Long id,
        String title,
        BigDecimal price,
        Integer capacity,
        Integer beds,
        Integer availableSpots,
        boolean available,          // can be now unavailable
        LocalDate availableFrom,
        ListingType type,
        GenderRestriction genderRestriction,
        String governateName,
        String areaName,
        String coverUrl,        // card cover photo
        Long listerId,
        Double averageRating,
        long ratingCount
) {}