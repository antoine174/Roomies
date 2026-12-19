package com.rommies.service;

import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.ListingCardDto;
import com.rommies.dto.ListingCardRow;
import com.rommies.dto.ListingDetailsDto;
import com.rommies.dto.ListingDetailsRow;
import com.rommies.dto.ListingRatingSummaryDto;
import com.rommies.entity.Listing;
import com.rommies.entity.ListingMedia;
import com.rommies.entity.User;
import com.rommies.enums.ListingStatus;
import com.rommies.mapper.ListingMapper;
import com.rommies.repository.FavoriteRepository;
import com.rommies.repository.ListingMediaRepository;
import com.rommies.repository.ListingRatingRepository;
import com.rommies.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@Service
public class FavoriteService {

    private final UserRepository userRepository;
    private final FavoriteRepository favoriteRepository;
    private final ListingMediaRepository listingMediaRepository;
    private final ListingRatingRepository listingRatingRepository;
    private final ListingMapper listingMapper;

    public FavoriteService(
            UserRepository userRepository,
            FavoriteRepository favoriteRepository,
            ListingMediaRepository listingMediaRepository,
            ListingRatingRepository listingRatingRepository,
            ListingMapper listingMapper) {
        this.userRepository = userRepository;
        this.favoriteRepository = favoriteRepository;
        this.listingMediaRepository = listingMediaRepository;
        this.listingRatingRepository = listingRatingRepository;
        this.listingMapper = listingMapper;
    }

    public Page<ListingCardDto> getFavoriteListings(AuthenticationDto authenticationDto, int page, int size) {
        User user = resolveUser(authenticationDto);
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50));
        Page<ListingCardRow> rows = favoriteRepository.findFavoriteListings(user.getId(), pageable);
        Map<Long, ListingRatingSummaryDto> ratings = ListingRatingService.summarizeByListingIds(
                listingRatingRepository,
                rows.getContent().stream().map(ListingCardRow::id).toList()
        );
        return rows.map(row -> {
            ListingRatingSummaryDto summary = ratings.get(row.id());
            return listingMapper.toCard(
                    row,
                    summary != null ? summary.averageRating() : null,
                    summary != null ? summary.ratingCount() : 0L
            );
        });
    }

    public ListingDetailsDto getFavoriteListingDetails(AuthenticationDto authenticationDto, Long listingId) {
        User user = resolveUser(authenticationDto);
        ListingDetailsRow row = favoriteRepository.findFavoriteDetailsById(user.getId(), listingId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Favorite listing not found"));
        List<ListingMedia> media = listingMediaRepository.findByListIdOrderByCoverDescPositionAsc(listingId);
        ListingRatingSummaryDto summary = ListingRatingService.summarizeListing(listingRatingRepository, listingId);
        return listingMapper.toDetails(row, media, summary.averageRating(), summary.ratingCount());
    }

    public List<Long> getFavoriteListingIds(AuthenticationDto authenticationDto) {
        User user = resolveUser(authenticationDto);
        return favoriteRepository.findFavoriteListingIds(user.getId());
    }

    @Transactional
    public void saveFavorite(AuthenticationDto authenticationDto, Long listingId) {
        User user = resolveUser(authenticationDto);
        Listing listing = favoriteRepository.findById(listingId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));
        if (listing.getStatus() == ListingStatus.DECLINED || listing.isHiddenByBan()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found");
        }

        boolean alreadySaved = user.getFavoriteListings().stream()
                .anyMatch(fav -> listingId.equals(fav.getListId()));
        if (!alreadySaved) {
            user.getFavoriteListings().add(listing);
            userRepository.save(user);
        }
    }

    @Transactional
    public void deleteFavorite(AuthenticationDto authenticationDto, Long listingId) {
        User user = resolveUser(authenticationDto);
        boolean removed = user.getFavoriteListings().removeIf(fav -> listingId.equals(fav.getListId()));
        if (!removed) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Favorite not found");
        }
        userRepository.save(user);
    }

    private User resolveUser(AuthenticationDto authenticationDto) {
        if (authenticationDto == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated");
        }
        return userRepository.findByFirebaseUid(authenticationDto.getFirebaseUid())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }
}
