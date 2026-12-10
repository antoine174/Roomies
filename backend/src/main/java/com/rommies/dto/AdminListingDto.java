package com.rommies.dto;

import com.rommies.enums.GenderRestriction;
import com.rommies.enums.ListingStatus;
import com.rommies.enums.ListingType;
import java.math.BigDecimal;

// service to client
public record AdminListingDto(
        Long id,
        String title,
        BigDecimal price,
        Integer capacity,
        Integer availableSpots,
        ListingType type,
        GenderRestriction genderRestriction,
        String governateName,
        String areaName,
        String coverUrl,
        ListingStatus status,
        Integer countFlags,
        Long listerId,
        String listerUsername,
        String listerEmail
) {}