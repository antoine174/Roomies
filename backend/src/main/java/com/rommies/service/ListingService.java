package com.rommies.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.rommies.dto.AdminListingDto;
import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.CreateListingRequest;
import com.rommies.dto.ListingCardDto;
import com.rommies.dto.ListingCardRow;
import com.rommies.dto.ListingDetailsDto;
import com.rommies.dto.ListingDetailsRow;
import com.rommies.dto.ListingFilterDto;
import com.rommies.dto.ListingRatingSummaryDto;
import com.rommies.dto.ListingResponse;
import com.rommies.dto.MapListingDto;
import com.rommies.dto.MapListingRow;
import com.rommies.dto.MyListingDto;
import com.rommies.entity.Listing;
import com.rommies.entity.ListingMedia;
import com.rommies.entity.User;
import com.rommies.enums.AccountStatus;
import com.rommies.enums.GenderRestriction;
import com.rommies.enums.ListingStatus;
import com.rommies.enums.Role;
import com.rommies.exception.ListerNotVerifiedException;
import com.rommies.mapper.ListingMapper;
import com.rommies.repository.ListingMediaRepository;
import com.rommies.repository.ListingRatingRepository;
import com.rommies.repository.ListingRepository;

import jakarta.transaction.Transactional;
import com.rommies.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Service
public class ListingService {
    private static final double KM_PER_DEGREE_LAT = 111.045;

    private final ListingRepository listingRepository;
    private final ListingMediaRepository listingMediaRepository;
    private final ListingRatingRepository listingRatingRepository;
    private final ListingMapper listingMapper;
    private final UserRepository userRepository;

    public ListingService(
            ListingRepository listingRepository,
            ListingMediaRepository listingMediaRepository,
            ListingRatingRepository listingRatingRepository,
            ListingMapper listingMapper,
            UserRepository userRepository) {
        this.listingRepository = listingRepository;
        this.listingMediaRepository = listingMediaRepository;
        this.listingRatingRepository = listingRatingRepository;
        this.listingMapper = listingMapper;
        this.userRepository = userRepository;
    }

    @Transactional
    public ListingResponse createListing(CreateListingRequest request, Authentication authentication) {
        User user = resolveAuthenticatedUser(authentication);
        if (user.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Account is unavailable.");
        }
        if (user.getRole() != Role.LISTER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only lister accounts can create listings.");
        }
        if (!user.isVerified()) {
            throw new ListerNotVerifiedException();
        }
        Listing saved = listingRepository.save(listingMapper.toEntity(request, user.getId()));
        return listingMapper.toResponse(saved);
    }

    private User resolveAuthenticatedUser(Authentication authentication) {
        if (authentication == null
                || !(authentication.getPrincipal() instanceof AuthenticationDto authDto)
                || authDto.getFirebaseUid() == null
                || authDto.getFirebaseUid().isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated");
        }
        return userRepository.findByFirebaseUid(authDto.getFirebaseUid())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User account not found"));
    }

    public void assertOwner(Long listingId, Long userId) {
        Listing listing = listingRepository.findById(listingId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));
        if (listing.getListUserId() != null && !listing.getListUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You don't own this listing");
        }
    }

    public Page<ListingCardDto> getHomeListings(int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50));
        return mapCardPageWithRatings(listingRepository.findHomeListings(pageable));
    }

    public Page<ListingCardDto> searchListings(ListingFilterDto filterDto) {
        ListingFilterDto filter = filterDto != null ? filterDto : new ListingFilterDto();

        if (filter.getMinPrice() != null && filter.getMinPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "minPrice must be non-negative");
        }
        if (filter.getMaxPrice() != null && filter.getMaxPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "maxPrice must be non-negative");
        }
        if (filter.getMinPrice() != null && filter.getMaxPrice() != null
                && filter.getMinPrice().compareTo(filter.getMaxPrice()) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "minPrice cannot be greater than maxPrice");
        }
        if (filter.getMinBeds() != null && filter.getMinBeds() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "minBeds must be non-negative");
        }

        int page = filter.getPage() != null ? filter.getPage() : 0;
        int size = filter.getSize() != null ? filter.getSize() : 12;
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50));

        return mapCardPageWithRatings(listingRepository.findFilteredListings(filter, pageable));
    }

    private Page<ListingCardDto> mapCardPageWithRatings(Page<ListingCardRow> rows) {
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

    public ListingDetailsDto getListingDetails(Long id) {
        ListingDetailsRow row = listingRepository.findDetailsById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));
        List<ListingMedia> media = listingMediaRepository.findByListIdOrderByCoverDescPositionAsc(id);
        ListingRatingSummaryDto summary = ListingRatingService.summarizeListing(listingRatingRepository, id);
        return listingMapper.toDetails(row, media, summary.averageRating(), summary.ratingCount());
    }

    public List<MapListingDto> getNearbyListings(
            double lat,
            double lng,
            double radiusKm,
            BigDecimal maxPrice,
            Integer minBeds,
            GenderRestriction genderRestriction,
            Long areaId
    ) {
        validateLatLng(lat, lng);
        double clampedRadius = Math.min(Math.max(radiusKm, 0.5), 100.0);

        // Rectangular bounding-box pre-filter so PostgreSQL uses idx_listing_status_lat_lng before Haversine
        double latDelta = clampedRadius / KM_PER_DEGREE_LAT;
        double lngDelta = clampedRadius / (KM_PER_DEGREE_LAT * Math.max(0.1, Math.cos(Math.toRadians(lat))));
        double minLat = Math.max(-90.0, lat - latDelta);
        double maxLat = Math.min(90.0, lat + latDelta);
        double minLng = Math.max(-180.0, lng - lngDelta);
        double maxLng = Math.min(180.0, lng + lngDelta);

        String gender = genderRestriction != null ? genderRestriction.name() : null;
        List<MapListingRow> rows = listingRepository
                .findNearbyListings(lat, lng, minLat, maxLat, minLng, maxLng, clampedRadius, maxPrice, minBeds, gender, areaId);
        return mapRowsWithRatings(rows);
    }

    public List<MapListingDto> getListingsInBounds(
            double minLat,
            double maxLat,
            double minLng,
            double maxLng,
            BigDecimal maxPrice,
            Integer minBeds,
            GenderRestriction genderRestriction,
            Long areaId
    ) {
        validateLatLng(minLat, minLng);
        validateLatLng(maxLat, maxLng);
        if (minLat > maxLat || minLng > maxLng) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid map bounds");
        }
        String gender = genderRestriction != null ? genderRestriction.name() : null;
        List<MapListingRow> rows = listingRepository
                .findListingsInBounds(minLat, maxLat, minLng, maxLng, maxPrice, minBeds, gender, areaId);
        return mapRowsWithRatings(rows);
    }

    private List<MapListingDto> mapRowsWithRatings(List<MapListingRow> rows) {
        Map<Long, ListingRatingSummaryDto> ratings = ListingRatingService.summarizeByListingIds(
                listingRatingRepository,
                rows.stream().map(MapListingRow::getId).toList()
        );
        return rows.stream()
                .map(row -> {
                    ListingRatingSummaryDto summary = ratings.get(row.getId());
                    return listingMapper.toMapDto(
                            row,
                            summary != null ? summary.averageRating() : null,
                            summary != null ? summary.ratingCount() : 0L
                    );
                })
                .toList();
    }

    private void validateLatLng(double lat, double lng) {
        if (Double.isNaN(lat) || Double.isNaN(lng) || lat < -90.0 || lat > 90.0 || lng < -180.0 || lng > 180.0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Coordinates out of range");
        }
    }

    public Page<AdminListingDto> getAdminListings(ListingStatus status, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50));
        return listingRepository.findAdminListings(status, pageable).map(listingMapper::toAdminCard);
    }

    public ListingDetailsDto getAdminListingDetails(Long id) {
        ListingDetailsRow row = listingRepository.findAdminDetailsById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));
        List<ListingMedia> media = listingMediaRepository.findByListIdOrderByCoverDescPositionAsc(id);
        ListingRatingSummaryDto summary = ListingRatingService.summarizeListing(listingRatingRepository, id);
        return listingMapper.toDetails(row, media, summary.averageRating(), summary.ratingCount());
    }

    @Transactional
    public ListingResponse reviewListing(Long id, ListingStatus decision) {
        Listing listing = listingRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));

        // A pending listing can be approved or declined
        // An approved listing can be declined
        // A declined listing can be re-approved
        ListingStatus current = listing.getStatus();
        boolean allowed = current == ListingStatus.PENDING
                || (current == ListingStatus.APPROVED && decision == ListingStatus.DECLINED)
                || (current == ListingStatus.DECLINED && decision == ListingStatus.APPROVED);
        if (!allowed) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Listing was already reviewed");
        }

        listing.setStatus(decision);
        return listingMapper.toResponse(listingRepository.save(listing));
    }

    public Page<MyListingDto> getListerListings(Long userId, ListingStatus status, int page, int size) {
    Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50));
    String statusName = status != null ? status.name() : null;

    return listingRepository.findByLister(userId, statusName, pageable)
            .map(r -> new MyListingDto(
                    r.getListId(),
                    r.getTitle(),
                    r.getPrice(),
                    r.getType(),
                    r.getStatus(),
                    r.getCapacity(),
                    r.getAvailableSpots(),
                    r.getBeds(),
                    r.getAvailableFrom() != null ? r.getAvailableFrom().toLocalDate() : null,
                    r.getCountFlags(),
                    r.getAreaName(),
                    r.getCoverUrl()));
    }
}
