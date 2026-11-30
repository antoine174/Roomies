package com.rommies.controller;

import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.SaveMediaRequest;
import com.rommies.dto.UploadSignature;
import com.rommies.entity.User;
import com.rommies.repository.UserRepository;
import com.rommies.service.ListingMediaService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

@RestController
@RequestMapping("/listings")
@CrossOrigin(origins = "*")
public class ListingMediaController {
    private final ListingMediaService listingMediaService;
    private final UserRepository userRepository;

    @Autowired
    public ListingMediaController(
            ListingMediaService listingMediaService,
            @Autowired(required = false) UserRepository userRepository) {
        this.listingMediaService = listingMediaService;
        this.userRepository = userRepository;
    }

    public ListingMediaController(ListingMediaService listingMediaService) {
        this(listingMediaService, null);
    }

    @PostMapping({"/{listingId}/media/upload-signature", "/{listingId}/upload-signature"})
    public UploadSignature sign(
            @PathVariable Long listingId,
            @RequestParam(required = false) Long userId,
            Principal principal) {
        Long resolvedUserId = userId != null ? userId : resolveUserId(principal);
        return listingMediaService.createSignature(listingId, resolvedUserId);
    }

    @PostMapping("/{listingId}/media")
    public ResponseEntity<Void> addMedia(
            @PathVariable Long listingId,
            @RequestParam(required = false) Long userId,
            @Valid @RequestBody SaveMediaRequest request,
            Principal principal) {
        Long resolvedUserId = userId != null ? userId : resolveUserId(principal);
        listingMediaService.addMedia(listingId, resolvedUserId, request);
        return ResponseEntity.noContent().build();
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
}
