package com.rommies.controller;

import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.CreateBookingRequestDto;
import com.rommies.service.BookingRequestService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/bookings")
@CrossOrigin(origins = "*")
public class BookingRequestController {

    private final BookingRequestService bookingRequestService;

    public BookingRequestController(BookingRequestService bookingRequestService) {
        this.bookingRequestService = bookingRequestService;
    }

    @PostMapping
    public ResponseEntity<?> createRequest(
            @AuthenticationPrincipal AuthenticationDto auth,
            @Valid @RequestBody CreateBookingRequestDto dto) {
        return bookingRequestService.createRequest(auth, dto);
    }

    @PutMapping("/{requestId}")
    public ResponseEntity<?> updateRequest(
            @AuthenticationPrincipal AuthenticationDto auth,
            @PathVariable Long requestId,
            @Valid @RequestBody CreateBookingRequestDto dto) {
        return bookingRequestService.updateRequest(auth, requestId, dto);
    }

    @GetMapping("/my")
    public ResponseEntity<?> getMyRequests(@AuthenticationPrincipal AuthenticationDto auth) {
        return bookingRequestService.getMyRequests(auth);
    }

    @GetMapping("/my/listing/{listId}")
    public ResponseEntity<?> getMyRequestStatusForListing(
            @AuthenticationPrincipal AuthenticationDto auth,
            @PathVariable Long listId) {
        return bookingRequestService.getMyRequestStatusForListing(auth, listId);
    }

    @GetMapping("/listing/{listId}")
    public ResponseEntity<?> getRequestsForListing(
            @AuthenticationPrincipal AuthenticationDto auth,
            @PathVariable Long listId) {
        return bookingRequestService.getRequestsForListing(auth, listId);
    }

    @GetMapping("/lister")
    public ResponseEntity<?> getRequestsForLister(@AuthenticationPrincipal AuthenticationDto auth) {
        return bookingRequestService.getRequestsForLister(auth);
    }

    @PatchMapping("/{requestId}/accept")
    public ResponseEntity<?> acceptRequest(
            @AuthenticationPrincipal AuthenticationDto auth,
            @PathVariable Long requestId) {
        return bookingRequestService.acceptRequest(auth, requestId);
    }

    @PatchMapping("/{requestId}/reject")
    public ResponseEntity<?> rejectRequest(
            @AuthenticationPrincipal AuthenticationDto auth,
            @PathVariable Long requestId) {
        return bookingRequestService.rejectRequest(auth, requestId);
    }
}
