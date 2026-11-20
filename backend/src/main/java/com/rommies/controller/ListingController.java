package com.rommies.controller;

import com.rommies.dto.ListingCardDto;
import com.rommies.dto.ListingDetailsDto;
import com.rommies.service.ListingService;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/listings")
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

}
