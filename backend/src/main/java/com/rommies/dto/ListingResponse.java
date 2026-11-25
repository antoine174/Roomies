package com.rommies.dto;

import com.rommies.enums.ListingStatus;
import com.rommies.enums.ListingType;
import java.math.BigDecimal;

public record ListingResponse(
    Long id,
    String title,
    BigDecimal price,
    int capacity,
    int availableSpots,
    ListingType type,
    ListingStatus status
) {}
