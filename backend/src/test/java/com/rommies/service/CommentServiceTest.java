package com.rommies.service;

import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.CommentResponseDto;
import com.rommies.dto.CreateCommentRequestDto;
import com.rommies.entity.Comment;
import com.rommies.entity.Listing;
import com.rommies.entity.ListingRating;
import com.rommies.entity.User;
import com.rommies.enums.BookingStatus;
import com.rommies.enums.ListingStatus;
import com.rommies.enums.Role;
import com.rommies.repository.BookingRequestRepository;
import com.rommies.repository.CommentRepository;
import com.rommies.repository.ListingRatingRepository;
import com.rommies.repository.ListingRepository;
import com.rommies.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CommentServiceTest {

    private CommentRepository commentRepository;
    private ListingRepository listingRepository;
    private UserRepository userRepository;
    private BookingRequestRepository bookingRequestRepository;
    private ListingRatingRepository listingRatingRepository;
    private CommentService commentService;

    @BeforeEach
    void setUp() {
        commentRepository = mock(CommentRepository.class);
        listingRepository = mock(ListingRepository.class);
        userRepository = mock(UserRepository.class);
        bookingRequestRepository = mock(BookingRequestRepository.class);
        listingRatingRepository = mock(ListingRatingRepository.class);
        commentService = new CommentService(
                commentRepository,
                listingRepository,
                userRepository,
                bookingRequestRepository,
                listingRatingRepository
        );
    }

    @Test
    void addListingCommentUsesAuthenticatedRenterAndReturnsSavedCommentWithRating() {
        AuthenticationDto auth = new AuthenticationDto("seeker@example.com", "seeker-uid");
        User author = new User(4L, "seeker-uid", "seeker", "seeker@example.com", Role.SEEKER, null, null);
        Listing listing = new Listing();
        listing.setListId(8L);
        listing.setListUserId(2L);
        listing.setStatus(ListingStatus.APPROVED);
        ListingRating rating = new ListingRating();
        rating.setScore(5);
        Instant createdAt = Instant.parse("2026-12-17T20:00:00Z");

        when(userRepository.findByFirebaseUid("seeker-uid")).thenReturn(Optional.of(author));
        when(listingRepository.findById(8L)).thenReturn(Optional.of(listing));
        when(bookingRequestRepository.existsByUserIdAndListIdAndStatus(4L, 8L, BookingStatus.ACCEPTED))
                .thenReturn(true);
        when(listingRatingRepository.findByListingIdAndUserId(8L, 4L)).thenReturn(Optional.of(rating));
        when(commentRepository.saveAndFlush(any(Comment.class))).thenAnswer(invocation -> {
            Comment comment = invocation.getArgument(0);
            comment.setId(12L);
            comment.setCreatedAt(createdAt);
            return comment;
        });

        CommentResponseDto response = commentService.addListingComment(
                8L, auth, new CreateCommentRequestDto("  Helpful detail  "));

        assertEquals(12L, response.id());
        assertEquals(8L, response.listingId());
        assertEquals(4L, response.userId());
        assertEquals("seeker", response.username());
        assertEquals("Helpful detail", response.content());
        assertEquals(createdAt, response.createdAt());
        assertEquals(5, response.rating());
        verify(commentRepository).saveAndFlush(argThat(comment ->
                comment.getUserId().equals(4L) && comment.getListingId().equals(8L)));
    }

    @Test
    void nonRenterCannotCommentOnListing() {
        AuthenticationDto auth = new AuthenticationDto("seeker@example.com", "seeker-uid");
        User author = new User(4L, "seeker-uid", "seeker", "seeker@example.com", Role.SEEKER, null, null);
        Listing listing = new Listing();
        listing.setListId(8L);
        listing.setListUserId(2L);
        listing.setStatus(ListingStatus.APPROVED);
        when(userRepository.findByFirebaseUid("seeker-uid")).thenReturn(Optional.of(author));
        when(listingRepository.findById(8L)).thenReturn(Optional.of(listing));
        when(bookingRequestRepository.existsByUserIdAndListIdAndStatus(4L, 8L, BookingStatus.ACCEPTED))
                .thenReturn(false);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () ->
                commentService.addListingComment(8L, auth, new CreateCommentRequestDto("text")));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(commentRepository, never()).saveAndFlush(any());
    }

    @Test
    void ownerCannotCommentOnOwnListing() {
        AuthenticationDto auth = new AuthenticationDto("lister@example.com", "lister-uid");
        User owner = new User(2L, "lister-uid", "lister", "lister@example.com", Role.LISTER, null, null);
        Listing listing = new Listing();
        listing.setListId(8L);
        listing.setListUserId(2L);
        listing.setStatus(ListingStatus.APPROVED);
        when(userRepository.findByFirebaseUid("lister-uid")).thenReturn(Optional.of(owner));
        when(listingRepository.findById(8L)).thenReturn(Optional.of(listing));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () ->
                commentService.addListingComment(8L, auth, new CreateCommentRequestDto("great place")));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(commentRepository, never()).saveAndFlush(any());
    }

    @Test
    void hiddenListingCannotBeCommentedOn() {
        AuthenticationDto auth = new AuthenticationDto("seeker@example.com", "seeker-uid");
        User author = new User(4L, "seeker-uid", "seeker", "seeker@example.com", Role.SEEKER, null, null);
        Listing listing = new Listing();
        listing.setListId(8L);
        listing.setListUserId(2L);
        listing.setStatus(ListingStatus.APPROVED);
        listing.setHiddenByBan(true);
        when(userRepository.findByFirebaseUid("seeker-uid")).thenReturn(Optional.of(author));
        when(listingRepository.findById(8L)).thenReturn(Optional.of(listing));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () ->
                commentService.addListingComment(8L, auth, new CreateCommentRequestDto("text")));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }
}
