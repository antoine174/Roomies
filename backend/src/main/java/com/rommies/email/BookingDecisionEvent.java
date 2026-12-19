package com.rommies.email;

import com.rommies.enums.BookingStatus;

import java.time.LocalDate;

public record BookingDecisionEvent(
        Long requestId,
        Long listId,
        String listingTitle,
        String seekerEmail,
        String seekerUsername,
        String listerUsername,
        int peopleCount,
        LocalDate endDate,
        boolean renewable,
        BookingStatus status
) {
}
