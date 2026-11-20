package com.rommies.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.rommies.entity.Listing;
import org.springframework.data.jpa.repository.Query;
import com.rommies.dto.ListingCardRow;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;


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
}