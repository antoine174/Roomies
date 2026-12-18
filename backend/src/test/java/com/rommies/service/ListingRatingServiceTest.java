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
import com.rommies.enums.Role;
import com.rommies.repository.BookingRequestRepository;
import com.rommies.repository.ListingRatingRepository;
import com.rommies.repository.ListingRatingRepository.ListingRatingAggregate;
import com.rommies.repository.ListingRepository;
import com.rommies.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ListingRatingServiceTest {

    private ListingRatingRepository listingRatingRepository;
    private ListingRepository listingRepository;
    private UserRepository userRepository;
    private BookingRequestRepository bookingRequestRepository;
    private ListingRatingService listingRatingService;

    private final AuthenticationDto auth = new AuthenticationDto("seeker@example.com", "seeker-uid");
    private final User seeker = new User(4L, "seeker-uid", "seeker", "seeker@example.com", Role.SEEKER, null, null);

    @BeforeEach
    void setUp() {
        listingRatingRepository = mock(ListingRatingRepository.class);
        listingRepository = mock(ListingRepository.class);
        userRepository = mock(UserRepository.class);
        bookingRequestRepository = mock(BookingRequestRepository.class);
        listingRatingService = new ListingRatingService(
                listingRatingRepository,
                listingRepository,
                userRepository,
                bookingRequestRepository
        );
    }

    private Listing approvedListing(Long id, Long ownerId) {
        Listing listing = new Listing();
        listing.setListId(id);
        listing.setListUserId(ownerId);
        listing.setStatus(ListingStatus.APPROVED);
        return listing;
    }

    private ListingRatingAggregate aggregate(Long listingId, Double avg, long count) {
        return new ListingRatingAggregate() {
            @Override public Long getListingId() { return listingId; }
            @Override public Double getAverageRating() { return avg; }
            @Override public long getRatingCount() { return count; }
        };
    }

    @Test
    void getRatingSummaryReturnsRoundedAverageAndCount() {
        when(listingRepository.findById(8L)).thenReturn(Optional.of(approvedListing(8L, 2L)));
        when(listingRatingRepository.findSummaryByListingId(8L))
                .thenReturn(Optional.of(aggregate(8L, 4.3333, 3L)));

        ListingRatingSummaryDto summary = listingRatingService.getRatingSummary(8L);

        assertEquals(8L, summary.listingId());
        assertEquals(4.3, summary.averageRating());
        assertEquals(3L, summary.ratingCount());
    }

    @Test
    void getRatingSummaryReturnsNullAverageWhenNoRatingsExist() {
        when(listingRepository.findById(8L)).thenReturn(Optional.of(approvedListing(8L, 2L)));
        when(listingRatingRepository.findSummaryByListingId(8L)).thenReturn(Optional.empty());

        ListingRatingSummaryDto summary = listingRatingService.getRatingSummary(8L);

        assertNull(summary.averageRating());
        assertEquals(0L, summary.ratingCount());
    }

    @Test
    void getMyRatingReturnsEligibilityAndExistingScore() {
        ListingRating existing = new ListingRating();
        existing.setScore(4);
        when(userRepository.findByFirebaseUid("seeker-uid")).thenReturn(Optional.of(seeker));
        when(listingRepository.findById(8L)).thenReturn(Optional.of(approvedListing(8L, 2L)));
        when(bookingRequestRepository.existsByUserIdAndListIdAndStatus(4L, 8L, BookingStatus.ACCEPTED))
                .thenReturn(true);
        when(listingRatingRepository.findByListingIdAndUserId(8L, 4L))
                .thenReturn(Optional.of(existing));

        MyListingRatingDto dto = listingRatingService.getMyRating(8L, auth);

        assertTrue(dto.canRate());
        assertEquals(4, dto.userRating());
    }

    @Test
    void getMyRatingReturnsCannotRateForNonRenter() {
        when(userRepository.findByFirebaseUid("seeker-uid")).thenReturn(Optional.of(seeker));
        when(listingRepository.findById(8L)).thenReturn(Optional.of(approvedListing(8L, 2L)));
        when(bookingRequestRepository.existsByUserIdAndListIdAndStatus(4L, 8L, BookingStatus.ACCEPTED))
                .thenReturn(false);
        when(listingRatingRepository.findByListingIdAndUserId(8L, 4L)).thenReturn(Optional.empty());

        MyListingRatingDto dto = listingRatingService.getMyRating(8L, auth);

        assertFalse(dto.canRate());
        assertNull(dto.userRating());
    }

    @Test
    void rateListingCreatesNewRatingAndReturnsUpdatedSummary() {
        when(userRepository.findByFirebaseUid("seeker-uid")).thenReturn(Optional.of(seeker));
        when(listingRepository.findById(8L)).thenReturn(Optional.of(approvedListing(8L, 2L)));
        when(bookingRequestRepository.existsByUserIdAndListIdAndStatus(4L, 8L, BookingStatus.ACCEPTED))
                .thenReturn(true);
        when(listingRatingRepository.findByListingIdAndUserId(8L, 4L)).thenReturn(Optional.empty());
        when(listingRatingRepository.saveAndFlush(any(ListingRating.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(listingRatingRepository.findSummaryByListingId(8L))
                .thenReturn(Optional.of(aggregate(8L, 5.0, 1L)));

        RateListingResponseDto response =
                listingRatingService.rateListing(8L, auth, new RateListingRequestDto(5));

        assertEquals(8L, response.listingId());
        assertEquals(5, response.userRating());
        assertEquals(5.0, response.averageRating());
        assertEquals(1L, response.ratingCount());
        verify(listingRatingRepository).saveAndFlush(argThat(r ->
                r.getListingId().equals(8L) && r.getUserId().equals(4L) && r.getScore().equals(5)));
    }

    @Test
    void rateListingUpdatesExistingRatingInsteadOfCreatingDuplicate() {
        ListingRating existing = new ListingRating();
        existing.setId(20L);
        existing.setListingId(8L);
        existing.setUserId(4L);
        existing.setScore(3);

        when(userRepository.findByFirebaseUid("seeker-uid")).thenReturn(Optional.of(seeker));
        when(listingRepository.findById(8L)).thenReturn(Optional.of(approvedListing(8L, 2L)));
        when(bookingRequestRepository.existsByUserIdAndListIdAndStatus(4L, 8L, BookingStatus.ACCEPTED))
                .thenReturn(true);
        when(listingRatingRepository.findByListingIdAndUserId(8L, 4L)).thenReturn(Optional.of(existing));
        when(listingRatingRepository.saveAndFlush(existing)).thenReturn(existing);
        when(listingRatingRepository.findSummaryByListingId(8L))
                .thenReturn(Optional.of(aggregate(8L, 4.5, 2L)));

        RateListingResponseDto response =
                listingRatingService.rateListing(8L, auth, new RateListingRequestDto(4));

        assertEquals(4, existing.getScore());
        assertEquals(4, response.userRating());
        assertEquals(4.5, response.averageRating());
        assertEquals(2L, response.ratingCount());
    }

    @Test
    void rateListingRejectsNonRenterWithForbidden() {
        when(userRepository.findByFirebaseUid("seeker-uid")).thenReturn(Optional.of(seeker));
        when(listingRepository.findById(8L)).thenReturn(Optional.of(approvedListing(8L, 2L)));
        when(bookingRequestRepository.existsByUserIdAndListIdAndStatus(4L, 8L, BookingStatus.ACCEPTED))
                .thenReturn(false);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () ->
                listingRatingService.rateListing(8L, auth, new RateListingRequestDto(5)));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(listingRatingRepository, never()).saveAndFlush(any());
    }

    @Test
    void rateListingRejectsOwnerWithForbidden() {
        User owner = new User(2L, "lister-uid", "lister", "lister@example.com", Role.LISTER, null, null);
        AuthenticationDto ownerAuth = new AuthenticationDto("lister@example.com", "lister-uid");
        when(userRepository.findByFirebaseUid("lister-uid")).thenReturn(Optional.of(owner));
        when(listingRepository.findById(8L)).thenReturn(Optional.of(approvedListing(8L, 2L)));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () ->
                listingRatingService.rateListing(8L, ownerAuth, new RateListingRequestDto(5)));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(listingRatingRepository, never()).saveAndFlush(any());
    }
}
