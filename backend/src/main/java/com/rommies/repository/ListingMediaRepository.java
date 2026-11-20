package com.rommies.repository;

import com.rommies.entity.ListingMedia;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ListingMediaRepository extends JpaRepository<ListingMedia, Long> {
  long countByListingId(Long listingId);
  List<ListingMedia> findByListingIdOrderByPositionAsc(Long listingId);
}