package com.rommies.controller;

import com.rommies.dto.CreateListingRequest;
import com.rommies.dto.ListingCardDto;
import com.rommies.dto.ListingDetailsDto;
import com.rommies.dto.ListingResponse;
import com.rommies.dto.MapListingDto;
import com.rommies.enums.GenderRestriction;
import com.rommies.service.ListingService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping({"/listings", "/api/listings"})
@CrossOrigin(origins = "*")
public class ListingController {

    private final ListingService listingService;

    public ListingController(ListingService listingService) {
        this.listingService = listingService;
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
            @Valid @RequestBody CreateListingRequest request,
            Authentication authentication) {
        ListingResponse created = listingService.createListing(request, authentication);
        return ResponseEntity.created(URI.create("/listings/" + created.id())).body(created);
    }
}
