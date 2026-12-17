package com.rommies.service;

import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.BookingRequestResponseDto;
import com.rommies.entity.BookingRequest;
import com.rommies.entity.User;
import com.rommies.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

final class BookingRequestSupport {

    private BookingRequestSupport() {
    }

    static User resolveAuthenticatedUser(AuthenticationDto auth, UserRepository userRepository) {
        if (auth == null || auth.getFirebaseUid() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated");
        }
        return userRepository.findByFirebaseUid(auth.getFirebaseUid())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    static BookingRequestResponseDto toResponseDto(BookingRequest r, String listingTitle, String seekerUsername) {
        return new BookingRequestResponseDto(
                r.getRequestId(),
                r.getListId(),
                listingTitle,
                seekerUsername,
                r.getPeopleCount(),
                r.getEndDate(),
                r.isRenewable(),
                r.getRequestedAt(),
                r.getStatus(),
                r.isActive()
        );
    }
}
