package com.rommies.service;

import com.rommies.entity.Listing;
import org.springframework.http.HttpStatus;
import com.rommies.repository.ListingRepository;
import org.springframework.stereotype.Service;
import java.util.UUID;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ListingService {
    private final ListingRepository listingRepository;

    public ListingService(ListingRepository listingRepository) {
        this.listingRepository = listingRepository;
    }
    
    public void assertOwner(UUID listingId, String username) {
        Listing listing = listingRepository.findById(listingId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));

        if(!listing.getOwnerUsername().equals(username)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "User is not the owner of the listing");
        }
    }
}
