package com.rommies.repository;

import com.rommies.dto.AdminListingRow;
import com.rommies.dto.ListingDetailsRow;
import com.rommies.enums.ListingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import com.rommies.entity.Listing;
import org.springframework.data.jpa.repository.Query;
import com.rommies.dto.ListingCardRow;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

// listing (joined with area and governate)
public interface ListingRepository extends JpaRepository<Listing, Long> {
    @Query(value = """
    select new com.rommies.dto.ListingCardRow(
        l.listId, l.title, l.price, l.capacity, l.beds, l.availableSpots, l.availableFrom,
        l.type, l.genderRestriction, g.name, a.name, m.publicId, m.format)
    from Listing l
    left join Area a on a.id = l.areaId
    left join Governate g on g.id = a.governateId
    left join ListingMedia m on m.listId = l.listId and m.cover = true
    where l.status = com.rommies.enums.ListingStatus.APPROVED
    order by case when l.availableSpots > 0 then 0 else 1 end, l.listId desc
    """,
    countQuery = """
    select count(l) from Listing l
    where l.status = com.rommies.enums.ListingStatus.APPROVED
    """)
    Page<ListingCardRow> findHomeListings(Pageable pageable);

    @Query("""
    select new com.rommies.dto.ListingDetailsRow(
        l.listId, l.title, l.price, l.capacity, l.beds, l.availableSpots, l.availableFrom,
        l.type, l.genderRestriction, l.rentalTerms, l.addressDetails, l.longitude, l.latitude,
        g.name, a.name)
    from Listing l
    left join Area a on a.id = l.areaId
    left join Governate g on g.id = a.governateId
    where l.listId = :id and l.status = com.rommies.enums.ListingStatus.APPROVED
    """)
    Optional<ListingDetailsRow> findDetailsById(@Param("id") Long id);


    @Query(value = """
    select new com.rommies.dto.AdminListingRow(
        l.listId, l.title, l.price, l.capacity, l.availableSpots, l.type, l.genderRestriction,
        g.name, a.name, m.publicId, m.format,
        l.status, l.countFlags, u.id, u.username, u.email)
    from Listing l
    left join Area a on a.id = l.areaId
    left join Governate g on g.id = a.governateId
    left join ListingMedia m on m.listId = l.listId and m.cover = true
    left join User u on u.id = l.listUserId
    where (:status is null or l.status = :status)
    order by l.listId desc
    """,
            countQuery = "select count(l) from Listing l where (:status is null or l.status = :status)")
    Page<AdminListingRow> findAdminListings(@Param("status") ListingStatus status, Pageable pageable);


    @Query("""
    select new com.rommies.dto.ListingDetailsRow(
        l.listId, l.title, l.price, l.capacity, l.beds, l.availableSpots, l.availableFrom,
        l.type, l.genderRestriction, l.rentalTerms, l.addressDetails, l.longitude, l.latitude,
        g.name, a.name)
    from Listing l
    left join Area a on a.id = l.areaId
    left join Governate g on g.id = a.governateId
    where l.listId = :id
    """)
    Optional<ListingDetailsRow> findAdminDetailsById(@Param("id") Long id);
}