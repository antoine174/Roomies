package com.rommies.controller;

import com.rommies.dto.UploadSignature;
import com.rommies.service.ListingMediaService;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/listings")
public class ListingMediaController {
    private final ListingMediaService listingMediaService;

    public ListingMediaController(ListingMediaService listingMediaService) {
        this.listingMediaService = listingMediaService;
    }

    @PostMapping("/{listingId}/media/upload-signature")
    public UploadSignature sign(@PathVariable UUID listingId, @RequestParam String username) {
        return listingMediaService.createSignature(listingId, username);
    }
}
