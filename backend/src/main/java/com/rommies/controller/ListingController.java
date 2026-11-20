package com.rommies.controller;

import com.rommies.dto.CreateListingRequest;
import com.rommies.dto.ListingResponse;
import com.rommies.service.ListingService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.net.URI;
import java.security.Principal;

@RestController
@RequestMapping("/listings")
public class ListingController {

  private final ListingService listingService;

  public ListingController(ListingService listingService) {
    this.listingService = listingService;
  }

  @PostMapping
  public ResponseEntity<ListingResponse> create(
      @Valid @RequestBody CreateListingRequest request, Principal principal) {
    Integer userId = Integer.valueOf(principal.getName());
    ListingResponse created = listingService.createListing(request, userId);
    return ResponseEntity.created(URI.create("/listings/" + created.id())).body(created);
  }
}
