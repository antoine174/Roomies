package com.rommies.controller;

import com.rommies.dto.CreateListingRequest;
import com.rommies.dto.ListingCardDto;
import com.rommies.dto.ListingDetailsDto;
import com.rommies.dto.ListingResponse;
import com.rommies.service.ListingService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.security.Principal;

@RestController
@RequestMapping("/listings")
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

    @GetMapping("/{id}")
    public ListingDetailsDto getListing(@PathVariable Long id) {
        return listingService.getListingDetails(id);
    }

    @PostMapping
    public ResponseEntity<ListingResponse> create(
            @Valid @RequestBody CreateListingRequest request,
            Principal principal) {
        Long userId = (principal != null) ? Long.valueOf(principal.getName()) : 2L;
        ListingResponse created = listingService.createListing(request, userId);
        return ResponseEntity.created(URI.create("/listings/" + created.id())).body(created);
    }
}
