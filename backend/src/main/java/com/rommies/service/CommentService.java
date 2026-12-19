package com.rommies.service;

import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.CommentResponseDto;
import com.rommies.dto.CreateCommentRequestDto;
import com.rommies.entity.Comment;
import com.rommies.entity.Listing;
import com.rommies.entity.User;
import com.rommies.enums.BookingStatus;
import com.rommies.enums.ListingStatus;
import com.rommies.repository.*;
import org.springframework.http.HttpStatus;
import com.rommies.entity.ListingRating;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class CommentService {

    private final CommentRepository commentRepository;
    private final ListingRepository listingRepository;
    private final UserRepository userRepository;
    private final BookingRequestRepository bookingRequestRepository;
    private final ListingRatingRepository listingRatingRepository;

    public CommentService(
            CommentRepository commentRepository,
            ListingRepository listingRepository,
            UserRepository userRepository, BookingRequestRepository bookingRequestRepository, ListingRatingRepository listingRatingRepository
    ) {
        this.commentRepository = commentRepository;
        this.listingRepository = listingRepository;
        this.userRepository = userRepository;
        this.bookingRequestRepository = bookingRequestRepository;
        this.listingRatingRepository = listingRatingRepository;
    }

    @Transactional(readOnly = true)
    public List<CommentResponseDto> getListingComments(Long listingId) {
        requireApprovedListing(listingId);
        return commentRepository.findResponsesByListingId(listingId);
    }

    @Transactional
    public CommentResponseDto addListingComment(
            Long listingId,
            AuthenticationDto auth,
            CreateCommentRequestDto request
    ) {
        if (auth == null || auth.getFirebaseUid() == null || auth.getFirebaseUid().isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated");
        }

        User author = userRepository.findByFirebaseUid(auth.getFirebaseUid())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        Listing listing = requireApprovedListing(listingId);

        if (author.getId().equals(listing.getListUserId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot comment on your own listing.");
        }
        boolean hasRented = bookingRequestRepository.existsByUserIdAndListIdAndStatus(
                author.getId(), listing.getListId(), BookingStatus.ACCEPTED);
        if (!hasRented) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only seekers who have rented this listing can leave a comment."
            );
        }

        Comment comment = new Comment();
        comment.setListingId(listing.getListId());
        comment.setUserId(author.getId());
        comment.setContent(request.content().trim());
        Comment saved = commentRepository.saveAndFlush(comment);

        Integer rating = listingRatingRepository.findByListingIdAndUserId(listing.getListId(), author.getId())
                .map(ListingRating::getScore)
                .orElse(null);

        return new CommentResponseDto(
                saved.getId(),
                saved.getListingId(),
                author.getId(),
                author.getUsername(),
                saved.getContent(),
                saved.getCreatedAt(),
                rating
        );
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
