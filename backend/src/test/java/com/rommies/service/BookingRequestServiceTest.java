package com.rommies.service;

import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.BookingRequestResponseDto;
import com.rommies.dto.CreateBookingRequestDto;
import com.rommies.entity.BookingRequest;
import com.rommies.entity.Listing;
import com.rommies.entity.User;
import com.rommies.enums.BookingStatus;
import com.rommies.enums.Role;
import com.rommies.repository.BookingRequestRepository;
import com.rommies.repository.ListingRepository;
import com.rommies.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class BookingRequestServiceTest {

    private BookingRequestRepository bookingRequestRepository;
    private ListingRepository listingRepository;
    private UserRepository userRepository;
    private BookingRequestService service;

    private User seeker;
    private User lister;
    private Listing listing;

    @BeforeEach
    void setUp() {
        bookingRequestRepository = mock(BookingRequestRepository.class);
        listingRepository = mock(ListingRepository.class);
        userRepository = mock(UserRepository.class);
        service = new BookingRequestService(bookingRequestRepository, listingRepository, userRepository);

        seeker = new User(3L, "uid_seeker", "student_seeker", "student@rommies.com", Role.SEEKER, null, null);
        lister = new User(2L, "uid_lister", "room_lister", "lister@rommies.com", Role.LISTER, null, null);

        listing = new Listing();
        listing.setListId(10L);
        listing.setTitle("Room in Smouha");
        listing.setListUserId(2L);
        listing.setCapacity(3);
        listing.setAvailableSpots(2);
    }

    @Test
    void createRequest_succeedsWhenSpotsAvailable() {
        AuthenticationDto auth = new AuthenticationDto("student@rommies.com", "uid_seeker");
        CreateBookingRequestDto dto = new CreateBookingRequestDto(10L, 2, LocalDate.now().plusMonths(3), true);

        when(userRepository.findByFirebaseUid("uid_seeker")).thenReturn(Optional.of(seeker));
        when(listingRepository.findById(10L)).thenReturn(Optional.of(listing));
        when(bookingRequestRepository.existsByUserIdAndListIdAndActiveTrue(3L, 10L)).thenReturn(false);
        when(bookingRequestRepository.save(any(BookingRequest.class))).thenAnswer(inv -> {
            BookingRequest br = inv.getArgument(0);
            br.setRequestId(100L);
            br.setRequestedAt(Instant.now());
            return br;
        });

        ResponseEntity<?> response = service.createRequest(auth, dto);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        BookingRequestResponseDto body = (BookingRequestResponseDto) response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.requestId()).isEqualTo(100L);
        assertThat(body.status()).isEqualTo(BookingStatus.PENDING);
        assertThat(body.active()).isTrue();
        assertThat(body.renewable()).isTrue();
    }

    @Test
    void createRequest_rejectsWhenExceedingAvailableSpots() {
        AuthenticationDto auth = new AuthenticationDto("student@rommies.com", "uid_seeker");
        CreateBookingRequestDto dto = new CreateBookingRequestDto(10L, 4, LocalDate.now().plusMonths(3), false);

        when(userRepository.findByFirebaseUid("uid_seeker")).thenReturn(Optional.of(seeker));
        when(listingRepository.findById(10L)).thenReturn(Optional.of(listing));

        ResponseEntity<?> response = service.createRequest(auth, dto);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        verify(bookingRequestRepository, never()).save(any());
    }

    @Test
    void createRequest_rejectsDuplicateActiveRequest() {
        AuthenticationDto auth = new AuthenticationDto("student@rommies.com", "uid_seeker");
        CreateBookingRequestDto dto = new CreateBookingRequestDto(10L, 1, LocalDate.now().plusMonths(3), false);

        when(userRepository.findByFirebaseUid("uid_seeker")).thenReturn(Optional.of(seeker));
        when(listingRepository.findById(10L)).thenReturn(Optional.of(listing));
        when(bookingRequestRepository.existsByUserIdAndListIdAndActiveTrue(3L, 10L)).thenReturn(true);

        ResponseEntity<?> response = service.createRequest(auth, dto);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        verify(bookingRequestRepository, never()).save(any());
    }

    @Test
    void getMyRequestStatusForListing_returnsLatestStatus() {
        AuthenticationDto auth = new AuthenticationDto("student@rommies.com", "uid_seeker");
        BookingRequest req = new BookingRequest(100L, 3L, 10L, 1, LocalDate.now().plusMonths(2), false,
                Instant.now(), BookingStatus.PENDING, true);

        when(userRepository.findByFirebaseUid("uid_seeker")).thenReturn(Optional.of(seeker));
        when(bookingRequestRepository.findFirstByUserIdAndListIdOrderByRequestedAtDesc(3L, 10L))
                .thenReturn(Optional.of(req));
        when(listingRepository.findById(10L)).thenReturn(Optional.of(listing));

        ResponseEntity<?> response = service.getMyRequestStatusForListing(auth, 10L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        BookingRequestResponseDto body = (BookingRequestResponseDto) response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.status()).isEqualTo(BookingStatus.PENDING);
        assertThat(body.listingTitle()).isEqualTo("Room in Smouha");
    }

    @Test
    void updateRequest_updatesPendingOwnedRequest() {
        AuthenticationDto auth = new AuthenticationDto("student@rommies.com", "uid_seeker");
        LocalDate newEnd = LocalDate.now().plusMonths(6);
        CreateBookingRequestDto dto = new CreateBookingRequestDto(10L, 2, newEnd, true);
        BookingRequest existing = new BookingRequest(100L, 3L, 10L, 1, LocalDate.now().plusMonths(2), false,
                Instant.now(), BookingStatus.PENDING, true);

        when(userRepository.findByFirebaseUid("uid_seeker")).thenReturn(Optional.of(seeker));
        when(bookingRequestRepository.findById(100L)).thenReturn(Optional.of(existing));
        when(listingRepository.findById(10L)).thenReturn(Optional.of(listing));
        when(bookingRequestRepository.save(any(BookingRequest.class))).thenAnswer(inv -> inv.getArgument(0));

        ResponseEntity<?> response = service.updateRequest(auth, 100L, dto);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        BookingRequestResponseDto body = (BookingRequestResponseDto) response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.peopleCount()).isEqualTo(2);
        assertThat(body.endDate()).isEqualTo(newEnd);
        assertThat(body.renewable()).isTrue();
    }

    @Test
    void updateRequest_throwsForbiddenWhenNotOwner() {
        AuthenticationDto auth = new AuthenticationDto("student@rommies.com", "uid_seeker");
        CreateBookingRequestDto dto = new CreateBookingRequestDto(10L, 1, LocalDate.now().plusMonths(3), false);
        BookingRequest otherUserReq = new BookingRequest(100L, 99L, 10L, 1, LocalDate.now().plusMonths(2), false,
                Instant.now(), BookingStatus.PENDING, true);

        when(userRepository.findByFirebaseUid("uid_seeker")).thenReturn(Optional.of(seeker));
        when(bookingRequestRepository.findById(100L)).thenReturn(Optional.of(otherUserReq));

        assertThatThrownBy(() -> service.updateRequest(auth, 100L, dto))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));
        verify(bookingRequestRepository, never()).save(any());
    }

    @Test
    void updateRequest_rejectsWhenRequestIsNotPending() {
        AuthenticationDto auth = new AuthenticationDto("student@rommies.com", "uid_seeker");
        CreateBookingRequestDto dto = new CreateBookingRequestDto(10L, 1, LocalDate.now().plusMonths(3), false);
        BookingRequest acceptedReq = new BookingRequest(100L, 3L, 10L, 1, LocalDate.now().plusMonths(2), false,
                Instant.now(), BookingStatus.ACCEPTED, true);

        when(userRepository.findByFirebaseUid("uid_seeker")).thenReturn(Optional.of(seeker));
        when(bookingRequestRepository.findById(100L)).thenReturn(Optional.of(acceptedReq));

        ResponseEntity<?> response = service.updateRequest(auth, 100L, dto);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        verify(bookingRequestRepository, never()).save(any());
    }

    @Test
    void acceptRequest_succeedsLocksListingDecrementsSpotsAndKeepsActiveTrue() {
        AuthenticationDto auth = new AuthenticationDto("lister@rommies.com", "uid_lister");
        BookingRequest req = new BookingRequest(100L, 3L, 10L, 2, LocalDate.now().plusMonths(2), true,
                Instant.now(), BookingStatus.PENDING, true);

        when(userRepository.findByFirebaseUid("uid_lister")).thenReturn(Optional.of(lister));
        when(bookingRequestRepository.findById(100L)).thenReturn(Optional.of(req));
        when(listingRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(listing));
        when(bookingRequestRepository.save(any(BookingRequest.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.findById(3L)).thenReturn(Optional.of(seeker));

        ResponseEntity<?> response = service.acceptRequest(auth, 100L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        BookingRequestResponseDto body = (BookingRequestResponseDto) response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.status()).isEqualTo(BookingStatus.ACCEPTED);
        assertThat(body.active()).isTrue();
        assertThat(body.seekerUsername()).isEqualTo("student_seeker");
        assertThat(listing.getAvailableSpots()).isZero();
        verify(listingRepository).findByIdForUpdate(10L);
        verify(listingRepository).save(listing);
        verify(bookingRequestRepository).save(req);
    }

    @Test
    void acceptRequest_throwsForbiddenWhenNotListingOwner() {
        AuthenticationDto auth = new AuthenticationDto("student@rommies.com", "uid_seeker");
        BookingRequest req = new BookingRequest(100L, 3L, 10L, 1, LocalDate.now().plusMonths(2), false,
                Instant.now(), BookingStatus.PENDING, true);

        when(userRepository.findByFirebaseUid("uid_seeker")).thenReturn(Optional.of(seeker));
        when(bookingRequestRepository.findById(100L)).thenReturn(Optional.of(req));
        when(listingRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(listing));

        assertThatThrownBy(() -> service.acceptRequest(auth, 100L))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));
        verify(listingRepository, never()).save(any());
        verify(bookingRequestRepository, never()).save(any());
    }

    @Test
    void acceptRequest_returnsConflictWhenAlreadyDecided() {
        AuthenticationDto auth = new AuthenticationDto("lister@rommies.com", "uid_lister");
        BookingRequest req = new BookingRequest(100L, 3L, 10L, 1, LocalDate.now().plusMonths(2), false,
                Instant.now(), BookingStatus.ACCEPTED, true);

        when(userRepository.findByFirebaseUid("uid_lister")).thenReturn(Optional.of(lister));
        when(bookingRequestRepository.findById(100L)).thenReturn(Optional.of(req));
        when(listingRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(listing));

        ResponseEntity<?> response = service.acceptRequest(auth, 100L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(listing.getAvailableSpots()).isEqualTo(2);
        verify(listingRepository, never()).save(any());
        verify(bookingRequestRepository, never()).save(any());
    }

    @Test
    void acceptRequest_returnsConflictWhenInsufficientSpots() {
        AuthenticationDto auth = new AuthenticationDto("lister@rommies.com", "uid_lister");
        BookingRequest req = new BookingRequest(100L, 3L, 10L, 3, LocalDate.now().plusMonths(2), false,
                Instant.now(), BookingStatus.PENDING, true);

        when(userRepository.findByFirebaseUid("uid_lister")).thenReturn(Optional.of(lister));
        when(bookingRequestRepository.findById(100L)).thenReturn(Optional.of(req));
        when(listingRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(listing));

        ResponseEntity<?> response = service.acceptRequest(auth, 100L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(listing.getAvailableSpots()).isEqualTo(2);
        assertThat(req.getStatus()).isEqualTo(BookingStatus.PENDING);
        verify(listingRepository, never()).save(any());
        verify(bookingRequestRepository, never()).save(any());
    }

    @Test
    void rejectRequest_succeedsAndSetsActiveFalseWithoutTouchingSpots() {
        AuthenticationDto auth = new AuthenticationDto("lister@rommies.com", "uid_lister");
        BookingRequest req = new BookingRequest(100L, 3L, 10L, 1, LocalDate.now().plusMonths(2), false,
                Instant.now(), BookingStatus.PENDING, true);

        when(userRepository.findByFirebaseUid("uid_lister")).thenReturn(Optional.of(lister));
        when(bookingRequestRepository.findById(100L)).thenReturn(Optional.of(req));
        when(listingRepository.findById(10L)).thenReturn(Optional.of(listing));
        when(bookingRequestRepository.save(any(BookingRequest.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.findById(3L)).thenReturn(Optional.of(seeker));

        ResponseEntity<?> response = service.rejectRequest(auth, 100L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        BookingRequestResponseDto body = (BookingRequestResponseDto) response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.status()).isEqualTo(BookingStatus.REJECTED);
        assertThat(body.active()).isFalse();
        assertThat(listing.getAvailableSpots()).isEqualTo(2);
        verify(listingRepository, never()).save(any());
        verify(bookingRequestRepository).save(req);
    }

    @Test
    void rejectRequest_throwsForbiddenWhenNotListingOwner() {
        AuthenticationDto auth = new AuthenticationDto("student@rommies.com", "uid_seeker");
        BookingRequest req = new BookingRequest(100L, 3L, 10L, 1, LocalDate.now().plusMonths(2), false,
                Instant.now(), BookingStatus.PENDING, true);

        when(userRepository.findByFirebaseUid("uid_seeker")).thenReturn(Optional.of(seeker));
        when(bookingRequestRepository.findById(100L)).thenReturn(Optional.of(req));
        when(listingRepository.findById(10L)).thenReturn(Optional.of(listing));

        assertThatThrownBy(() -> service.rejectRequest(auth, 100L))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));
        verify(bookingRequestRepository, never()).save(any());
    }

    @Test
    void rejectRequest_returnsConflictWhenNotPending() {
        AuthenticationDto auth = new AuthenticationDto("lister@rommies.com", "uid_lister");
        BookingRequest req = new BookingRequest(100L, 3L, 10L, 1, LocalDate.now().plusMonths(2), false,
                Instant.now(), BookingStatus.ACCEPTED, true);

        when(userRepository.findByFirebaseUid("uid_lister")).thenReturn(Optional.of(lister));
        when(bookingRequestRepository.findById(100L)).thenReturn(Optional.of(req));
        when(listingRepository.findById(10L)).thenReturn(Optional.of(listing));

        ResponseEntity<?> response = service.rejectRequest(auth, 100L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        verify(bookingRequestRepository, never()).save(any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void getRequestsForListing_returnsMappedRequestsForOwner() {
        AuthenticationDto auth = new AuthenticationDto("lister@rommies.com", "uid_lister");
        BookingRequest req = new BookingRequest(100L, 3L, 10L, 1, LocalDate.now().plusMonths(2), false,
                Instant.now(), BookingStatus.PENDING, true);

        when(userRepository.findByFirebaseUid("uid_lister")).thenReturn(Optional.of(lister));
        when(listingRepository.findById(10L)).thenReturn(Optional.of(listing));
        when(bookingRequestRepository.findByListIdOrderByRequestedAtDesc(10L)).thenReturn(List.of(req));
        when(userRepository.findAllById(List.of(3L))).thenReturn(List.of(seeker));

        ResponseEntity<?> response = service.getRequestsForListing(auth, 10L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        List<BookingRequestResponseDto> body = (List<BookingRequestResponseDto>) response.getBody();
        assertThat(body).hasSize(1);
        assertThat(body.get(0).listingTitle()).isEqualTo("Room in Smouha");
        assertThat(body.get(0).seekerUsername()).isEqualTo("student_seeker");
    }

    @Test
    void getRequestsForListing_throwsForbiddenForNonOwner() {
        AuthenticationDto auth = new AuthenticationDto("student@rommies.com", "uid_seeker");

        when(userRepository.findByFirebaseUid("uid_seeker")).thenReturn(Optional.of(seeker));
        when(listingRepository.findById(10L)).thenReturn(Optional.of(listing));

        assertThatThrownBy(() -> service.getRequestsForListing(auth, 10L))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));
        verify(bookingRequestRepository, never()).findByListIdOrderByRequestedAtDesc(any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void getRequestsForLister_returnsAllIncomingRequestsMapped() {
        AuthenticationDto auth = new AuthenticationDto("lister@rommies.com", "uid_lister");
        BookingRequest req = new BookingRequest(100L, 3L, 10L, 1, LocalDate.now().plusMonths(2), false,
                Instant.now(), BookingStatus.PENDING, true);

        when(userRepository.findByFirebaseUid("uid_lister")).thenReturn(Optional.of(lister));
        when(bookingRequestRepository.findByListerId(2L)).thenReturn(List.of(req));
        when(listingRepository.findAllById(List.of(10L))).thenReturn(List.of(listing));
        when(userRepository.findAllById(List.of(3L))).thenReturn(List.of(seeker));

        ResponseEntity<?> response = service.getRequestsForLister(auth);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        List<BookingRequestResponseDto> body = (List<BookingRequestResponseDto>) response.getBody();
        assertThat(body).hasSize(1);
        assertThat(body.get(0).listingTitle()).isEqualTo("Room in Smouha");
        assertThat(body.get(0).seekerUsername()).isEqualTo("student_seeker");
    }
}
