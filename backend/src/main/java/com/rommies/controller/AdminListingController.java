package com.rommies.controller;

import com.rommies.dto.AdminListingDto;
import com.rommies.dto.ListingDetailsDto;
import com.rommies.dto.ListingResponse;
import com.rommies.enums.ListingStatus;
import com.rommies.service.ListingService;
import org.springframework.http.ResponseEntity;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/listings")
public class AdminListingController {

    private final ListingService listingService;
    public AdminListingController(ListingService listingService) {
        this.listingService = listingService;
    }

    @GetMapping
    public Page<AdminListingDto> getAll(
            @RequestParam(required = false) ListingStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return listingService.getAdminListings(status, page, size);
    }

    @GetMapping("/{id}")
    public ListingDetailsDto getOne(@PathVariable Long id) {
        return listingService.getAdminListingDetails(id);
    }

    @PutMapping("/{id}/approve")
    public ListingResponse approve(@PathVariable Long id) {
        return listingService.reviewListing(id, ListingStatus.APPROVED);
    }

    @PutMapping("/{id}/decline")
    public ListingResponse decline(@PathVariable Long id) {
        return listingService.reviewListing(id, ListingStatus.DECLINED);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        listingService.deleteListing(id);
        return ResponseEntity.noContent().build();
    }
}
