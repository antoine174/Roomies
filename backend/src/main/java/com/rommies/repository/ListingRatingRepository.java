package com.rommies.repository;

import com.rommies.entity.ListingRating;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ListingRatingRepository extends JpaRepository<ListingRating, Long> {

    interface ListingRatingAggregate {
        Long getListingId();
        Double getAverageRating();
        long getRatingCount();
    }

    Optional<ListingRating> findByListingIdAndUserId(Long listingId, Long userId);

    @Query("""
            select r.listingId as listingId, avg(r.score) as averageRating, count(r) as ratingCount
            from ListingRating r
            where r.listingId = :listingId
            group by r.listingId
            """)
    Optional<ListingRatingAggregate> findSummaryByListingId(@Param("listingId") Long listingId);

    @Query("""
            select r.listingId as listingId, avg(r.score) as averageRating, count(r) as ratingCount
            from ListingRating r
            where r.listingId in :listingIds
            group by r.listingId
            """)
    List<ListingRatingAggregate> findSummariesByListingIds(@Param("listingIds") Collection<Long> listingIds);
}
