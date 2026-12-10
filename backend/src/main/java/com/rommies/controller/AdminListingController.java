package com.rommies.controller;

import com.rommies.dto.AdminListingDto;
import com.rommies.enums.ListingStatus;
import com.rommies.service.ListingService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/listings")
@PreAuthorize("hasAuthority('ADMIN')")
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
}
