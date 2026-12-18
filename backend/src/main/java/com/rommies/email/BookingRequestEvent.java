package com.rommies.email;

import java.time.LocalDate;

public record BookingRequestEvent(
        Long requestId,
        Long listId,
        String listingTitle,
        String listerEmail,
        String listerUsername,
        String seekerUsername,
        int peopleCount,
        LocalDate endDate,
        boolean renewable,
        boolean updated
) {
}
