package com.rommies.controller;

import java.math.BigDecimal;
import java.net.URI;
import java.security.Principal;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.CreateListingRequest;
import com.rommies.dto.ListingCardDto;
import com.rommies.dto.ListingDetailsDto;
import com.rommies.dto.ListingFilterDto;
import com.rommies.dto.ListingResponse;
import com.rommies.dto.MapListingDto;
import com.rommies.dto.MyListingDto;
import com.rommies.entity.User;
import com.rommies.enums.GenderRestriction;
import com.rommies.enums.ListingStatus;
import com.rommies.repository.UserRepository;
import com.rommies.service.ListingService;

import jakarta.validation.Valid;

@RestController
@RequestMapping({"/listings", "/api/listings"})
@CrossOrigin(origins = "*")
public class ListingController {

    private final ListingService listingService;
    private final UserRepository userRepository;

    @Autowired
    public ListingController(ListingService listingService, UserRepository userRepository) {
        this.listingService = listingService;
        this.userRepository = userRepository;
    }

    @GetMapping
    public Page<ListingCardDto> getListings(ListingFilterDto filterDto) {
        return listingService.searchListings(filterDto);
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
            @Valid @RequestBody CreateListingRequest request,
            Authentication authentication) {
        ListingResponse created = listingService.createListing(request, authentication);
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

    private Long requireUserId(Principal principal) {
        if (principal == null || userRepository == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Login required");
        }
        String firebaseUid;
        if (principal instanceof Authentication auth && auth.getPrincipal() instanceof AuthenticationDto dto) {
            firebaseUid = dto.getFirebaseUid();
        } else {
            firebaseUid = principal.getName();
        }
        return userRepository.findByFirebaseUid(firebaseUid)
                .map(User::getId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "No user for this account"));
    }

    @GetMapping("/mine")
    public Page<MyListingDto> getMyListings(
            @RequestParam(required = false) ListingStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size,
            Principal principal) {
        System.out.println("PRINCIPAL = " + (principal == null ? null : principal.getClass() + " / " + principal.getName()));
        return listingService.getListerListings(requireUserId(principal), status, page, size);
    }

    @GetMapping("/mine/{id}")
    public ListingDetailsDto getMyListingDetails(
            @PathVariable Long id,
            Authentication authentication) {
        return listingService.getMyListingDetails(id, authentication);
    }
}