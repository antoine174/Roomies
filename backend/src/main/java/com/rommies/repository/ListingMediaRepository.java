package com.rommies.repository;

import com.rommies.entity.ListingMedia;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ListingMediaRepository extends JpaRepository<ListingMedia, Long> {
    long countByListId(Long listId);

    // cover photo first, then by position
    List<ListingMedia> findByListIdOrderByCoverDescPositionAsc(Long listId);
}
