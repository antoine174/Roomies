package com.rommies.service;

import com.rommies.entity.Listing;
import org.springframework.http.HttpStatus;
import com.rommies.repository.ListingRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;
import com.rommies.mapper.ListingMapper;
import com.rommies.dto.CreateListingRequest;
import com.rommies.dto.ListingResponse;

@Service
public class ListingService {

  private final ListingRepository listingRepository;
  private final ListingMapper listingMapper;

  public ListingService(ListingRepository listingRepository, ListingMapper listingMapper) {
    this.listingRepository = listingRepository;
    this.listingMapper = listingMapper;
  }

  @Transactional
  public ListingResponse createListing(CreateListingRequest request, Integer userId) {
    Listing saved = listingRepository.save(listingMapper.toEntity(request, userId));
    return listingMapper.toResponse(saved);
  }

  public void assertOwner(Long listingId, Integer userId) {
    Listing listing = listingRepository.findById(listingId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));
    if (!listing.getListerId().equals(userId)) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You don't own this listing");
    }
  }
}