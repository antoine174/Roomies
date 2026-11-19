package com.rommies.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.rommies.entity.Listing;
import java.util.UUID;
import java.util.List;

public interface ListingRepository extends JpaRepository<Listing, UUID> {
    List<Listing> findByListingId(UUID listingId);
}
