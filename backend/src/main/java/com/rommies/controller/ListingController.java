package com.rommies.controller;

import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.CreateListingRequest;
import com.rommies.dto.ListingCardDto;
import com.rommies.dto.ListingDetailsDto;
import com.rommies.dto.ListingResponse;
import com.rommies.dto.MapListingDto;
import com.rommies.dto.MyListingDto;
import com.rommies.entity.User;
import com.rommies.enums.GenderRestriction;
import com.rommies.enums.ListingStatus;
import com.rommies.repository.UserRepository;
import com.rommies.service.ListingService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.net.URI;
import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping({"/listings", "/api/listings"})
@CrossOrigin(origins = "*")
public class ListingController {

    private final ListingService listingService;
    private final UserRepository userRepository;

    @Autowired
    public ListingController(ListingService listingService, @Autowired(required = false) UserRepository userRepository) {
        this.listingService = listingService;
        this.userRepository = userRepository;
    }

    public ListingController(ListingService listingService) {
        this(listingService, null);
    }

    @GetMapping
    public Page<ListingCardDto> getListings(@RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "12") int size) {
        return listingService.getHomeListings(page, size);
    }

    @GetMapping("/nearby")
    public List<MapListingDto> getNearbyListings(
            @RequestParam double lat,
            @RequestParam double lng,
            @RequestParam(defaultValue = "5") double radiusKm,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) Integer minBeds,
            @RequestParam(required = false) GenderRestriction genderRestriction,
            @RequestParam(required = false) Long areaId
    ) {
        return listingService.getNearbyListings(lat, lng, radiusKm, maxPrice, minBeds, genderRestriction, areaId);
    }

    @GetMapping("/bounds")
    public List<MapListingDto> getListingsInBounds(
            @RequestParam double minLat,
            @RequestParam double maxLat,
            @RequestParam double minLng,
            @RequestParam double maxLng,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) Integer minBeds,
            @RequestParam(required = false) GenderRestriction genderRestriction,
            @RequestParam(required = false) Long areaId
    ) {
        return listingService.getListingsInBounds(minLat, maxLat, minLng, maxLng, maxPrice, minBeds, genderRestriction, areaId);
    }

    @GetMapping("/{id}")
    public ListingDetailsDto getListing(@PathVariable Long id) {
        return listingService.getListingDetails(id);
    }

    @PostMapping
    public ResponseEntity<ListingResponse> create(
        @Valid @RequestBody CreateListingRequest request, Principal principal) {
        Long userId = resolveUserId(principal);
        ListingResponse created = listingService.createListing(request, userId);
        return ResponseEntity.created(URI.create("/listings/" + created.id())).body(created);
    }

    private Long resolveUserId(Principal principal) {
        if (principal instanceof Authentication auth && auth.getPrincipal() instanceof AuthenticationDto dto && userRepository != null) {
            return userRepository.findByFirebaseUid(dto.getFirebaseUid())
                    .map(User::getId)
                    .orElse(2L);
        }
        if (principal != null && principal.getName() != null) {
            try {
                return Long.valueOf(principal.getName());
            } catch (NumberFormatException ignored) {
                // fallback below
            }
        }
        return 2L;
    }

    @GetMapping("/mine")
    @PreAuthorize("hasRole('LISTER')")
    public Page<MyListingDto> getMyListings(
            @RequestParam(required = false) ListingStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size,
            Principal principal) {
        Long userId = resolveUserId(principal);
        return listingService.getListerListings(userId, status, page, size);
    }
}
