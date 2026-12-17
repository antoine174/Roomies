package com.rommies.controller;

import com.rommies.dto.AuthenticationDto;
import com.rommies.service.ListerBookingService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/bookings")
@CrossOrigin(origins = "*")
public class ListerBookingController {

    private final ListerBookingService listerBookingService;

    public ListerBookingController(ListerBookingService listerBookingService) {
        this.listerBookingService = listerBookingService;
    }

    @GetMapping("/listing/{listId}")
    public ResponseEntity<?> getRequestsForListing(
            @AuthenticationPrincipal AuthenticationDto auth,
            @PathVariable Long listId) {
        return listerBookingService.getRequestsForListing(auth, listId);
    }

    @GetMapping("/lister")
    public ResponseEntity<?> getRequestsForLister(@AuthenticationPrincipal AuthenticationDto auth) {
        return listerBookingService.getRequestsForLister(auth);
    }

    @PatchMapping("/{requestId}/accept")
    public ResponseEntity<?> acceptRequest(
            @AuthenticationPrincipal AuthenticationDto auth,
            @PathVariable Long requestId) {
        return listerBookingService.acceptRequest(auth, requestId);
    }

    @PatchMapping("/{requestId}/reject")
    public ResponseEntity<?> rejectRequest(
            @AuthenticationPrincipal AuthenticationDto auth,
            @PathVariable Long requestId) {
        return listerBookingService.rejectRequest(auth, requestId);
    }
}
