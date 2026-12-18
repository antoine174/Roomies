package com.rommies.dto;

import com.rommies.enums.GenderRestriction;
import com.rommies.enums.ListingType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ListingDetailsDto(
        Long id,
        String title,
        BigDecimal price,
        Integer capacity,
        Integer beds,
        Integer availableSpots,
        boolean available,          //
        LocalDate availableFrom,
        ListingType type,
        GenderRestriction genderRestriction,
        String rentalTerms,
        String addressDetails,
        BigDecimal longitude,
        BigDecimal latitude,
        String governateName,
        String areaName,
        List<String> imageUrls,          //
        Long listerId,
        Double averageRating,
        long ratingCount
) {}