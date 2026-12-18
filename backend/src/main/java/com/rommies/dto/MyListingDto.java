package com.rommies.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record MyListingDto(
        Long id,
        String title,
        BigDecimal price,
        String type,
        String status,
        Integer capacity,
        Integer availableSpots,
        Integer beds,
        LocalDate availableFrom,
        Integer countFlags,
        String areaName,
        String coverUrl
) {}
