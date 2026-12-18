package com.rommies.controller;

import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.ListingRatingSummaryDto;
import com.rommies.dto.MyListingRatingDto;
import com.rommies.dto.RateListingRequestDto;
import com.rommies.dto.RateListingResponseDto;
import com.rommies.service.ListingRatingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/listings/{listingId}/ratings")
@RequiredArgsConstructor
public class ListingRatingController {

    private final ListingRatingService listingRatingService;

    @GetMapping
    public ListingRatingSummaryDto getRatingSummary(@PathVariable Long listingId) {
        return listingRatingService.getRatingSummary(listingId);
    }

    @GetMapping("/me")
    public MyListingRatingDto getMyRating(
            @PathVariable Long listingId,
            @AuthenticationPrincipal AuthenticationDto auth
    ) {
        return listingRatingService.getMyRating(listingId, auth);
    }

    @PutMapping
    public RateListingResponseDto rateListing(
            @PathVariable Long listingId,
            @AuthenticationPrincipal AuthenticationDto auth,
            @Valid @RequestBody RateListingRequestDto request
    ) {
        return listingRatingService.rateListing(listingId, auth, request);
    }
}
