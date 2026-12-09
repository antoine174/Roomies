package com.rommies.controller;

import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.ListingCardDto;
import com.rommies.dto.ListingDetailsDto;
import com.rommies.service.FavoriteService;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Endpoints for viewing, saving, and removing the authenticated user's favorite listings.
 */
@RestController
@RequestMapping("/users/favorites")
public class FavoriteController {

    private final FavoriteService favoriteService;

    public FavoriteController(FavoriteService favoriteService) {
        this.favoriteService = favoriteService;
    }

    @GetMapping
    public Page<ListingCardDto> getFavorites(
            @AuthenticationPrincipal AuthenticationDto authenticationDto,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return favoriteService.getFavoriteListings(authenticationDto, page, size);
    }

    @GetMapping("/ids")
    public List<Long> getFavoriteIds(@AuthenticationPrincipal AuthenticationDto authenticationDto) {
        return favoriteService.getFavoriteListingIds(authenticationDto);
    }

    @GetMapping("/{listingId}")
    public ListingDetailsDto getFavoriteDetails(
            @AuthenticationPrincipal AuthenticationDto authenticationDto,
            @PathVariable Long listingId) {
        return favoriteService.getFavoriteListingDetails(authenticationDto, listingId);
    }

    @PostMapping("/{listingId}")
    public ResponseEntity<Void> saveFavorite(
            @AuthenticationPrincipal AuthenticationDto authenticationDto,
            @PathVariable Long listingId) {
        favoriteService.saveFavorite(authenticationDto, listingId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{listingId}")
    public ResponseEntity<Void> deleteFavorite(
            @AuthenticationPrincipal AuthenticationDto authenticationDto,
            @PathVariable Long listingId) {
        favoriteService.deleteFavorite(authenticationDto, listingId);
        return ResponseEntity.noContent().build();
    }
}
