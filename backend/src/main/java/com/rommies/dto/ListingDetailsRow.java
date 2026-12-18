package com.rommies.dto;

import com.rommies.enums.GenderRestriction;
import com.rommies.enums.ListingType;
import java.math.BigDecimal;
import java.time.LocalDate;

public record ListingDetailsRow(
        Long id,
        String title,
        BigDecimal price,
        Integer capacity,
        Integer beds,
        Integer availableSpots,
        LocalDate availableFrom,
        ListingType type,
        GenderRestriction genderRestriction,
        String rentalTerms,
        String addressDetails,
        BigDecimal longitude,
        BigDecimal latitude,
        String governateName,
        String areaName,
        Long listerId
) {}