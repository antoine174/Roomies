package com.rommies.service;

import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.BookingRequestResponseDto;
import com.rommies.dto.CreateBookingRequestDto;
import com.rommies.entity.BookingRequest;
import com.rommies.entity.Listing;
import com.rommies.entity.User;
import com.rommies.enums.BookingStatus;
import com.rommies.repository.BookingRequestRepository;
import com.rommies.repository.ListingRepository;
import com.rommies.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class BookingRequestService {

    private final BookingRequestRepository bookingRequestRepository;
    private final ListingRepository listingRepository;
    private final UserRepository userRepository;

    public BookingRequestService(
            BookingRequestRepository bookingRequestRepository,
            ListingRepository listingRepository,
            UserRepository userRepository) {
        this.bookingRequestRepository = bookingRequestRepository;
        this.listingRepository = listingRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ResponseEntity<?> createRequest(AuthenticationDto auth, CreateBookingRequestDto dto) {
        User seeker = resolveAuthenticatedUser(auth);

        Listing listing = listingRepository.findById(dto.listId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));

        if (dto.peopleCount() > listing.getAvailableSpots()) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body("Requested spots (" + dto.peopleCount() + ") exceed available spots ("
                            + listing.getAvailableSpots() + ").");
        }

        if (bookingRequestRepository.existsByUserIdAndListIdAndActiveTrue(seeker.getId(), listing.getListId())) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body("You already have an active booking request for this listing.");
        }

        BookingRequest request = new BookingRequest();
        request.setUserId(seeker.getId());
        request.setListId(listing.getListId());
        request.setPeopleCount(dto.peopleCount());
        request.setEndDate(dto.endDate());
        request.setRenewable(dto.renewable());
        request.setStatus(BookingStatus.PENDING);
        request.setActive(true);

        BookingRequest saved = bookingRequestRepository.save(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(toResponseDto(saved, listing.getTitle(), seeker.getUsername()));
    }

    @Transactional
    public ResponseEntity<?> updateRequest(AuthenticationDto auth, Long requestId, CreateBookingRequestDto dto) {
        User seeker = resolveAuthenticatedUser(auth);

        BookingRequest request = bookingRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking request not found"));

        if (!request.getUserId().equals(seeker.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You don't own this booking request");
        }

        if (request.getStatus() != BookingStatus.PENDING || !request.isActive()) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body("Only active pending booking requests can be edited.");
        }

        Listing listing = listingRepository.findById(request.getListId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));

        if (dto.peopleCount() > listing.getAvailableSpots()) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body("Requested spots (" + dto.peopleCount() + ") exceed available spots ("
                            + listing.getAvailableSpots() + ").");
        }

        request.setPeopleCount(dto.peopleCount());
        request.setEndDate(dto.endDate());
        request.setRenewable(dto.renewable());

        BookingRequest saved = bookingRequestRepository.save(request);
        return ResponseEntity.ok(toResponseDto(saved, listing.getTitle(), seeker.getUsername()));
    }

    public ResponseEntity<?> getMyRequests(AuthenticationDto auth) {
        User seeker = resolveAuthenticatedUser(auth);
        List<BookingRequest> requests = bookingRequestRepository.findByUserIdOrderByRequestedAtDesc(seeker.getId());

        List<Long> listIds = requests.stream().map(BookingRequest::getListId).distinct().toList();
        Map<Long, String> listingTitles = listingRepository.findAllById(listIds).stream()
                .collect(Collectors.toMap(Listing::getListId, Listing::getTitle));

        List<BookingRequestResponseDto> body = requests.stream()
                .map(r -> toResponseDto(
                        r,
                        listingTitles.getOrDefault(r.getListId(), "Listing #" + r.getListId()),
                        seeker.getUsername()))
                .toList();

        return ResponseEntity.ok(body);
    }

    public ResponseEntity<?> getMyRequestStatusForListing(AuthenticationDto auth, Long listId) {
        User seeker = resolveAuthenticatedUser(auth);
        BookingRequest request = bookingRequestRepository
                .findFirstByUserIdAndListIdOrderByRequestedAtDesc(seeker.getId(), listId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "No booking request found for this listing"));

        String listingTitle = listingRepository.findById(listId)
                .map(Listing::getTitle)
                .orElse("Listing #" + listId);

        return ResponseEntity.ok(toResponseDto(request, listingTitle, seeker.getUsername()));
    }

    private User resolveAuthenticatedUser(AuthenticationDto auth) {
        if (auth == null || auth.getFirebaseUid() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated");
        }
        return userRepository.findByFirebaseUid(auth.getFirebaseUid())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private BookingRequestResponseDto toResponseDto(BookingRequest r, String listingTitle, String seekerUsername) {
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
