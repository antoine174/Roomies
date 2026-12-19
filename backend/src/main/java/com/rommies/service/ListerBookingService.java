package com.rommies.service;

import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.BookingRequestResponseDto;
import com.rommies.email.BookingDecisionEvent;
import com.rommies.entity.BookingRequest;
import com.rommies.entity.Listing;
import com.rommies.entity.User;
import com.rommies.enums.BookingStatus;
import com.rommies.repository.BookingRequestRepository;
import com.rommies.repository.ListingRepository;
import com.rommies.repository.UserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class ListerBookingService {

    private final BookingRequestRepository bookingRequestRepository;
    private final ListingRepository listingRepository;
    private final UserRepository userRepository;
    private final ApplicationEventPublisher eventPublisher;

    public ListerBookingService(
            BookingRequestRepository bookingRequestRepository,
            ListingRepository listingRepository,
            UserRepository userRepository,
            ApplicationEventPublisher eventPublisher) {
        this.bookingRequestRepository = bookingRequestRepository;
        this.listingRepository = listingRepository;
        this.userRepository = userRepository;
        this.eventPublisher = eventPublisher;
    }

    public ResponseEntity<?> getRequestsForListing(AuthenticationDto auth, Long listId) {
        User lister = BookingRequestSupport.resolveAuthenticatedUser(auth, userRepository);
        Listing listing = loadOwnedListing(listId, lister.getId());
        List<BookingRequest> requests = bookingRequestRepository.findByListIdOrderByRequestedAtDesc(listing.getListId());

        Map<Long, String> seekerUsernames = loadSeekerUsernames(requests);
        List<BookingRequestResponseDto> body = requests.stream()
                .map(r -> BookingRequestSupport.toResponseDto(
                        r,
                        listing.getTitle(),
                        seekerUsernames.getOrDefault(r.getUserId(), "User #" + r.getUserId())))
                .toList();

        return ResponseEntity.ok(body);
    }

    public ResponseEntity<?> getRequestsForLister(AuthenticationDto auth) {
        User lister = BookingRequestSupport.resolveAuthenticatedUser(auth, userRepository);
        List<BookingRequest> requests = bookingRequestRepository.findByListerId(lister.getId());

        List<Long> listIds = requests.stream().map(BookingRequest::getListId).distinct().toList();
        Map<Long, String> listingTitles = listingRepository.findAllById(listIds).stream()
                .collect(Collectors.toMap(Listing::getListId, Listing::getTitle));
        Map<Long, String> seekerUsernames = loadSeekerUsernames(requests);

        List<BookingRequestResponseDto> body = requests.stream()
                .map(r -> BookingRequestSupport.toResponseDto(
                        r,
                        listingTitles.getOrDefault(r.getListId(), "Listing #" + r.getListId()),
                        seekerUsernames.getOrDefault(r.getUserId(), "User #" + r.getUserId())))
                .toList();

        return ResponseEntity.ok(body);
    }

    @Transactional
    public ResponseEntity<?> acceptRequest(AuthenticationDto auth, Long requestId) {
        User lister = BookingRequestSupport.resolveAuthenticatedUser(auth, userRepository);
        BookingRequest request = loadBookingRequestForUpdate(requestId);
        Listing listing = loadOwnedListingForUpdate(request.getListId(), lister.getId());

        if (request.getStatus() != BookingStatus.PENDING || !request.isActive()) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body("Only active pending booking requests can be accepted.");
        }

        if (listing.getAvailableSpots() < request.getPeopleCount()) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body("Not enough available spots (" + listing.getAvailableSpots()
                            + ") for requested count (" + request.getPeopleCount() + ").");
        }

        listing.setAvailableSpots(listing.getAvailableSpots() - request.getPeopleCount());
        listingRepository.save(listing);

        // Keep active = true so the partial unique index prevents duplicate requests by an accepted seeker
        request.setStatus(BookingStatus.ACCEPTED);
        BookingRequest saved = bookingRequestRepository.save(request);

        User seeker = userRepository.findById(saved.getUserId()).orElse(null);
        publishDecisionEvent(saved, listing, lister, seeker);

        return ResponseEntity.ok(
                BookingRequestSupport.toResponseDto(saved, listing.getTitle(), resolveSeekerUsername(saved.getUserId(), seeker)));
    }

    @Transactional
    public ResponseEntity<?> rejectRequest(AuthenticationDto auth, Long requestId) {
        User lister = BookingRequestSupport.resolveAuthenticatedUser(auth, userRepository);
        BookingRequest request = loadBookingRequestForUpdate(requestId);
        Listing listing = loadOwnedListing(request.getListId(), lister.getId());

        if (request.getStatus() != BookingStatus.PENDING || !request.isActive()) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body("Only active pending booking requests can be rejected.");
        }

        request.setStatus(BookingStatus.REJECTED);
        request.setActive(false);
        BookingRequest saved = bookingRequestRepository.save(request);

        User seeker = userRepository.findById(saved.getUserId()).orElse(null);
        publishDecisionEvent(saved, listing, lister, seeker);

        return ResponseEntity.ok(
                BookingRequestSupport.toResponseDto(saved, listing.getTitle(), resolveSeekerUsername(saved.getUserId(), seeker)));
    }

    private BookingRequest loadBookingRequestForUpdate(Long requestId) {
        return bookingRequestRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking request not found"));
    }

    private Listing loadOwnedListing(Long listId, Long listerId) {
        return requireOwnedListing(listingRepository.findById(listId), listerId);
    }

    private Listing loadOwnedListingForUpdate(Long listId, Long listerId) {
        return requireOwnedListing(listingRepository.findByIdForUpdate(listId), listerId);
    }

    private Listing requireOwnedListing(Optional<Listing> listingOpt, Long listerId) {
        Listing listing = listingOpt
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));
        if (!listing.getListUserId().equals(listerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You don't own this listing");
        }
        return listing;
    }

    private Map<Long, String> loadSeekerUsernames(List<BookingRequest> requests) {
        List<Long> userIds = requests.stream().map(BookingRequest::getUserId).distinct().toList();
        return userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, User::getUsername));
    }

    private void publishDecisionEvent(BookingRequest saved, Listing listing, User lister, User seeker) {
        if (seeker == null || seeker.getEmail() == null || seeker.getEmail().isBlank()) {
            return;
        }
        eventPublisher.publishEvent(new BookingDecisionEvent(
                saved.getRequestId(),
                listing.getListId(),
                listing.getTitle(),
                seeker.getEmail(),
                seeker.getUsername(),
                lister.getUsername(),
                saved.getPeopleCount(),
                saved.getEndDate(),
                saved.isRenewable(),
                saved.getStatus()
        ));
    }

    private String resolveSeekerUsername(Long userId, User seeker) {
        return seeker != null ? seeker.getUsername() : "User #" + userId;
    }
}
