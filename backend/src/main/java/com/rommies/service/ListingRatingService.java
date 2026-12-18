package com.rommies.service;

import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.ListingRatingSummaryDto;
import com.rommies.dto.MyListingRatingDto;
import com.rommies.dto.RateListingRequestDto;
import com.rommies.dto.RateListingResponseDto;
import com.rommies.entity.Listing;
import com.rommies.entity.ListingRating;
import com.rommies.entity.User;
import com.rommies.enums.BookingStatus;
import com.rommies.enums.ListingStatus;
import com.rommies.repository.BookingRequestRepository;
import com.rommies.repository.ListingRatingRepository;
import com.rommies.repository.ListingRepository;
import com.rommies.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

@Service
public class ListingRatingService {

    private final ListingRatingRepository listingRatingRepository;
    private final ListingRepository listingRepository;
    private final UserRepository userRepository;
    private final BookingRequestRepository bookingRequestRepository;

    public ListingRatingService(
            ListingRatingRepository listingRatingRepository,
            ListingRepository listingRepository,
            UserRepository userRepository,
            BookingRequestRepository bookingRequestRepository
    ) {
        this.listingRatingRepository = listingRatingRepository;
        this.listingRepository = listingRepository;
        this.userRepository = userRepository;
        this.bookingRequestRepository = bookingRequestRepository;
    }

    @Transactional(readOnly = true)
    public ListingRatingSummaryDto getRatingSummary(Long listingId) {
        requireApprovedListing(listingId);
        return buildSummary(listingId);
    }

    @Transactional(readOnly = true)
    public MyListingRatingDto getMyRating(Long listingId, AuthenticationDto auth) {
        User user = requireAuthenticatedUser(auth);
        Listing listing = requireApprovedListing(listingId);

        boolean canRate = !user.getId().equals(listing.getListUserId())
                && bookingRequestRepository.existsByUserIdAndListIdAndStatus(
                        user.getId(), listing.getListId(), BookingStatus.ACCEPTED);

        Integer userRating = listingRatingRepository.findByListingIdAndUserId(listing.getListId(), user.getId())
                .map(ListingRating::getScore)
                .orElse(null);

        return new MyListingRatingDto(listing.getListId(), canRate, userRating);
    }

    @Transactional
    public RateListingResponseDto rateListing(
            Long listingId,
            AuthenticationDto auth,
            RateListingRequestDto request
    ) {
        User user = requireAuthenticatedUser(auth);
        Listing listing = requireApprovedListing(listingId);

        if (user.getId().equals(listing.getListUserId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot rate your own listing.");
        }
        boolean hasRented = bookingRequestRepository.existsByUserIdAndListIdAndStatus(
                user.getId(), listing.getListId(), BookingStatus.ACCEPTED);
        if (!hasRented) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only seekers who have rented this listing can rate it."
            );
        }

        ListingRating rating = listingRatingRepository
                .findByListingIdAndUserId(listing.getListId(), user.getId())
                .orElseGet(() -> {
                    ListingRating created = new ListingRating();
                    created.setListingId(listing.getListId());
                    created.setUserId(user.getId());
                    return created;
                });
        rating.setScore(request.score());
        ListingRating saved = listingRatingRepository.saveAndFlush(rating);

        ListingRatingSummaryDto summary = buildSummary(listing.getListId());
        return new RateListingResponseDto(
                listing.getListId(),
                saved.getScore(),
                summary.averageRating(),
                summary.ratingCount()
        );
    }

    private ListingRatingSummaryDto buildSummary(Long listingId) {
        return summarizeListing(listingRatingRepository, listingId);
    }

    public static Double roundAverage(Double average) {
        if (average == null) {
            return null;
        }
        return Math.round(average * 10.0) / 10.0;
    }

    public static ListingRatingSummaryDto summarizeListing(
            ListingRatingRepository listingRatingRepository,
            Long listingId
    ) {
        return listingRatingRepository.findSummaryByListingId(listingId)
                .map(agg -> new ListingRatingSummaryDto(
                        listingId,
                        roundAverage(agg.getAverageRating()),
                        agg.getRatingCount()
                ))
                .orElseGet(() -> new ListingRatingSummaryDto(listingId, null, 0L));
    }

    public static Map<Long, ListingRatingSummaryDto> summarizeByListingIds(
            ListingRatingRepository listingRatingRepository,
            Collection<Long> listingIds
    ) {
        if (listingIds == null || listingIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, ListingRatingSummaryDto> result = new HashMap<>();
        for (ListingRatingRepository.ListingRatingAggregate agg
                : listingRatingRepository.findSummariesByListingIds(listingIds)) {
            result.put(
                    agg.getListingId(),
                    new ListingRatingSummaryDto(
                            agg.getListingId(),
                            roundAverage(agg.getAverageRating()),
                            agg.getRatingCount()
                    )
            );
        }
        return result;
    }

    private User requireAuthenticatedUser(AuthenticationDto auth) {
        if (auth == null || auth.getFirebaseUid() == null || auth.getFirebaseUid().isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated");
        }
        return userRepository.findByFirebaseUid(auth.getFirebaseUid())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private Listing requireApprovedListing(Long listingId) {
        Listing listing = listingRepository.findById(listingId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));
        if (listing.getStatus() != ListingStatus.APPROVED || listing.isHiddenByBan()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found");
        }
        return listing;
    }
}
