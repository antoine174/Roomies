package com.rommies.dto;

import com.rommies.enums.BookingStatus;

import java.time.Instant;
import java.time.LocalDate;

public record BookingRequestResponseDto(
        Long requestId,
        Long listId,
        String listingTitle,
        String seekerUsername,
        Integer peopleCount,
        LocalDate endDate,
        boolean renewable,
        Instant requestedAt,
        BookingStatus status,
        boolean active
) {}
