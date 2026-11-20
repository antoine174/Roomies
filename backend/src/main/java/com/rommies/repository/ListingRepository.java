package com.rommies.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.rommies.entity.Listing;

public interface ListingRepository extends JpaRepository<Listing, Long> {
}
