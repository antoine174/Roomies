package com.rommies.controller;

import com.rommies.dto.SaveMediaRequest;
import com.rommies.dto.UploadSignature;
import com.rommies.service.ListingMediaService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

@RestController
@RequestMapping("/listings")
@CrossOrigin(origins = "*")
public class ListingMediaController {
    private final ListingMediaService listingMediaService;

    public ListingMediaController(ListingMediaService listingMediaService) {
        this.listingMediaService = listingMediaService;
    }

    @PostMapping({"/{listingId}/media/upload-signature", "/{listingId}/upload-signature"})
    public UploadSignature sign(
            @PathVariable Long listingId,
            @RequestParam(required = false) Long userId,
            Principal principal) {
        Long resolvedUserId = userId != null
                ? userId
                : (principal != null ? Long.valueOf(principal.getName()) : 2L);
        return listingMediaService.createSignature(listingId, resolvedUserId);
    }

    @PostMapping("/{listingId}/media")
    public ResponseEntity<Void> addMedia(
            @PathVariable Long listingId,
            @RequestParam(required = false) Long userId,
            @Valid @RequestBody SaveMediaRequest request,
            Principal principal) {
        Long resolvedUserId = userId != null
                ? userId
                : (principal != null ? Long.valueOf(principal.getName()) : 2L);
        listingMediaService.addMedia(listingId, resolvedUserId, request);
        return ResponseEntity.noContent().build();
    }
}
