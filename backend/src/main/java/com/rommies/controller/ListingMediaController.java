package com.rommies.controller;

import com.rommies.dto.UploadSignature;
import com.rommies.service.ListingMediaService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/listings")
public class ListingMediaController {
    private final ListingMediaService listingMediaService;

    public ListingMediaController(ListingMediaService listingMediaService) {
        this.listingMediaService = listingMediaService;
    }

    @PostMapping("/{listingId}/media/upload-signature")
    public UploadSignature sign(@PathVariable Long listingId, @RequestParam Integer userId) {
        return listingMediaService.createSignature(listingId, userId);
    }
}
