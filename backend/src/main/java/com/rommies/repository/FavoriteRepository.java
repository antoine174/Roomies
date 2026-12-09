package com.rommies.repository;

import com.rommies.dto.ListingCardRow;
import com.rommies.dto.ListingDetailsRow;
import com.rommies.entity.Listing;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Repository for querying a user's favorite listings in card, detail, and ID-list views.
 */
public interface FavoriteRepository extends JpaRepository<Listing, Long> {

    @Query(value = """
    select new com.rommies.dto.ListingCardRow(
        l.listId, l.title, l.price, l.capacity, l.beds, l.availableSpots, l.availableFrom,
        l.type, l.genderRestriction, g.name, a.name, m.publicId, m.format)
    from User u
    join u.favoriteListings l
    left join Area a on a.id = l.areaId
    left join Governate g on g.id = a.governateId
    left join ListingMedia m on m.listId = l.listId and m.cover = true
    where u.id = :userId
      and l.status in (com.rommies.enums.ListingStatus.APPROVED, com.rommies.enums.ListingStatus.PENDING)
    order by case when l.availableSpots > 0 then 0 else 1 end, l.listId desc
    """,
    countQuery = """
    select count(l)
    from User u
    join u.favoriteListings l
    where u.id = :userId
      and l.status in (com.rommies.enums.ListingStatus.APPROVED, com.rommies.enums.ListingStatus.PENDING)
    """)
    Page<ListingCardRow> findFavoriteListings(@Param("userId") Long userId, Pageable pageable);

    @Query("""
    select new com.rommies.dto.ListingDetailsRow(
        l.listId, l.title, l.price, l.capacity, l.beds, l.availableSpots, l.availableFrom,
        l.type, l.genderRestriction, l.rentalTerms, l.addressDetails, l.longitude, l.latitude,
        g.name, a.name)
    from User u
    join u.favoriteListings l
    left join Area a on a.id = l.areaId
    left join Governate g on g.id = a.governateId
    where u.id = :userId
      and l.listId = :listingId
      and l.status = com.rommies.enums.ListingStatus.APPROVED
    """)
    Optional<ListingDetailsRow> findFavoriteDetailsById(
            @Param("userId") Long userId,
            @Param("listingId") Long listingId);

    @Query("""
    select l.listId
    from User u
    join u.favoriteListings l
    where u.id = :userId
    order by l.listId desc
    """)
    List<Long> findFavoriteListingIds(@Param("userId") Long userId);
}
