package com.rommies.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;

public record CreateBookingRequestDto(
        @NotNull(message = "Listing id is required") Long listId,
        @NotNull(message = "People count is required")
        @Positive(message = "People count must be at least 1") Integer peopleCount,
        @NotNull(message = "End date is required")
        @Future(message = "End date must be in the future") LocalDate endDate,
        boolean renewable
) {}
