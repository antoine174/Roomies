package com.rommies.dto;

import com.rommies.enums.GenderRestriction;
import com.rommies.enums.ListingType;
import java.math.BigDecimal;
import java.time.LocalDate;

// database to service
public record ListingCardRow(
        Long id,
        String title,
        BigDecimal price,
        Integer capacity,
        Integer beds,
        Integer availableSpots,
        LocalDate availableFrom,
        ListingType type,
        GenderRestriction genderRestriction,
        String governateName,
        String areaName,
        String coverPublicId,
        String coverFormat,
        Long listerId
) {}