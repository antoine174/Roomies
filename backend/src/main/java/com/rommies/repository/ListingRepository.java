package com.rommies.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.rommies.dto.AdminListingRow;
import com.rommies.dto.ListingCardRow;
import com.rommies.dto.ListingDetailsRow;
import com.rommies.dto.ListingFilterDto;
import com.rommies.dto.MapListingRow;
import com.rommies.dto.MyListingRow;
import com.rommies.entity.Listing;
import com.rommies.enums.GenderRestriction;
import com.rommies.enums.ListingStatus;
import com.rommies.enums.ListingType;

import jakarta.persistence.LockModeType;

// listing (joined with area and governate)
public interface ListingRepository extends JpaRepository<Listing, Long> {
    @Query(value = """
    select new com.rommies.dto.ListingCardRow(
        l.listId, l.title, l.price, l.capacity, l.beds, l.availableSpots, l.availableFrom,
        l.type, l.genderRestriction, g.name, a.name, m.publicId, m.format, l.listUserId)
    from Listing l
    left join Area a on a.id = l.areaId
    left join Governate g on g.id = a.governateId
    left join ListingMedia m on m.listId = l.listId and m.cover = true
    where l.status = com.rommies.enums.ListingStatus.APPROVED
      and l.hiddenByBan = false
    order by case when l.availableSpots > 0 then 0 else 1 end, l.listId desc
    """,
    countQuery = """
    select count(l) from Listing l
    where l.status = com.rommies.enums.ListingStatus.APPROVED
      and l.hiddenByBan = false
    """)
    Page<ListingCardRow> findHomeListings(Pageable pageable);

    default Page<ListingCardRow> findFilteredListings(ListingFilterDto filter, Pageable pageable) {
        return findFilteredListingsQuery(
                filter.getMinPrice(),
                filter.getMaxPrice(),
                filter.getAreaId(),
                filter.getType(),
                filter.getMinBeds(),
                filter.getMoveInDate(),
                filter.getGenderRestriction(),
                pageable
        );
    }

    @Query(value = """
    select new com.rommies.dto.ListingCardRow(
        l.listId, l.title, l.price, l.capacity, l.beds, l.availableSpots, l.availableFrom,
        l.type, l.genderRestriction, g.name, a.name, m.publicId, m.format, l.listUserId)
    from Listing l
    left join Area a on a.id = l.areaId
    left join Governate g on g.id = a.governateId
    left join ListingMedia m on m.listId = l.listId and m.cover = true
    where l.status = com.rommies.enums.ListingStatus.APPROVED
      and l.hiddenByBan = false
      and (:minPrice is null or l.price >= :minPrice)
      and (:maxPrice is null or l.price <= :maxPrice)
      and (:areaId is null or l.areaId = :areaId)
      and (:type is null or l.type = :type)
      and (:minBeds is null or l.beds >= :minBeds)
      and (cast(:moveInDate as date) is null or l.availableFrom <= :moveInDate)
      and (:genderRestriction is null or l.genderRestriction = :genderRestriction)
    order by case when l.availableSpots > 0 then 0 else 1 end, l.listId desc
    """,
    countQuery = """
    select count(l) from Listing l
    where l.status = com.rommies.enums.ListingStatus.APPROVED
      and l.hiddenByBan = false
      and (:minPrice is null or l.price >= :minPrice)
      and (:maxPrice is null or l.price <= :maxPrice)
      and (:areaId is null or l.areaId = :areaId)
      and (:type is null or l.type = :type)
      and (:minBeds is null or l.beds >= :minBeds)
      and (cast(:moveInDate as date) is null or l.availableFrom <= :moveInDate)
      and (:genderRestriction is null or l.genderRestriction = :genderRestriction)
    """)
    Page<ListingCardRow> findFilteredListingsQuery(
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice,
            @Param("areaId") Long areaId,
            @Param("type") ListingType type,
            @Param("minBeds") Integer minBeds,
            @Param("moveInDate") LocalDate moveInDate,
            @Param("genderRestriction") GenderRestriction genderRestriction,
            Pageable pageable
    );

    @Query("""
    select new com.rommies.dto.ListingDetailsRow(
        l.listId, l.title, l.price, l.capacity, l.beds, l.availableSpots, l.availableFrom,
        l.type, l.genderRestriction, l.rentalTerms, l.addressDetails, l.longitude, l.latitude,
        g.name, a.name, l.listUserId)
    from Listing l
    left join Area a on a.id = l.areaId
    left join Governate g on g.id = a.governateId
    where l.listId = :id
      and l.status = com.rommies.enums.ListingStatus.APPROVED
      and l.hiddenByBan = false
    """)
    Optional<ListingDetailsRow> findDetailsById(@Param("id") Long id);

    @Query("""
    select new com.rommies.dto.ListingDetailsRow(
        l.listId, l.title, l.price, l.capacity, l.beds, l.availableSpots, l.availableFrom,
        l.type, l.genderRestriction, l.rentalTerms, l.addressDetails, l.longitude, l.latitude,
        g.name, a.name, l.listUserId)
    from Listing l
    left join Area a on a.id = l.areaId
    left join Governate g on g.id = a.governateId
    where l.listId = :id
      and l.listUserId = :userId
    """)
    Optional<ListingDetailsRow> findOwnerDetailsById(@Param("id") Long id, @Param("userId") Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from Listing l where l.listId = :id")
    Optional<Listing> findByIdForUpdate(@Param("id") Long id);

    @Modifying
    @Query(value = """
            update listing
            set is_hidden_by_ban = true, hidden_reason = :reason, hidden_at = :hiddenAt
            where list_user_id = :ownerId
              and status in ('APPROVED', 'PENDING')
              and is_hidden_by_ban = false
            """, nativeQuery = true)
    int hideApprovedListingsByOwnerId(
            @Param("ownerId") Long ownerId,
            @Param("reason") String reason,
            @Param("hiddenAt") java.time.Instant hiddenAt
    );

    @Query(value = """
    SELECT * FROM (
        SELECT
            l.list_id AS id,
            l.title AS title,
            l.latitude AS latitude,
            l.longitude AS longitude,
            l.address_details AS addressDetails,
            l.price AS price,
            l.capacity AS capacity,
            l.beds AS beds,
            l.available_spots AS availableSpots,
            l.available_from AS availableFrom,
            l.type AS type,
            l.gender_restriction AS genderRestriction,
            l.area_id AS areaId,
            l.list_user_id AS listerId,
            a.area_name AS areaName,
            g.governate_name AS governateName,
            m.public_id AS coverPublicId,
            m.format AS coverFormat,
            (
                6371.0 * acos(
                    least(1.0, greatest(-1.0,
                        cos(radians(:lat)) * cos(radians(CAST(l.latitude AS double precision)))
                        * cos(radians(CAST(l.longitude AS double precision)) - radians(:lng))
                        + sin(radians(:lat)) * sin(radians(CAST(l.latitude AS double precision)))
                    ))
                )
            ) AS distanceKm
        FROM listing l
        LEFT JOIN area a ON a.area_id = l.area_id
        LEFT JOIN governate g ON g.governate_id = a.governate_id
        LEFT JOIN listing_media m ON m.list_id = l.list_id AND m.is_cover = TRUE
        WHERE l.status = 'APPROVED'
          AND l.is_hidden_by_ban = FALSE
          AND l.latitude IS NOT NULL
          AND l.longitude IS NOT NULL
          AND l.latitude BETWEEN :minLat AND :maxLat
          AND l.longitude BETWEEN :minLng AND :maxLng
          AND (CAST(:maxPrice AS numeric) IS NULL OR l.price <= CAST(:maxPrice AS numeric))
          AND (CAST(:minBeds AS integer) IS NULL OR l.beds >= CAST(:minBeds AS integer))
          AND (CAST(:genderRestriction AS varchar) IS NULL OR l.gender_restriction = CAST(:genderRestriction AS varchar))
          AND (CAST(:areaId AS bigint) IS NULL OR l.area_id = CAST(:areaId AS bigint))
    ) sub
    WHERE sub.distanceKm <= :radiusKm
    ORDER BY sub.distanceKm ASC, sub.id DESC
    LIMIT 200
    """, nativeQuery = true)
    List<MapListingRow> findNearbyListings(
            @Param("lat") double lat,
            @Param("lng") double lng,
            @Param("minLat") double minLat,
            @Param("maxLat") double maxLat,
            @Param("minLng") double minLng,
            @Param("maxLng") double maxLng,
            @Param("radiusKm") double radiusKm,
            @Param("maxPrice") BigDecimal maxPrice,
            @Param("minBeds") Integer minBeds,
            @Param("genderRestriction") String genderRestriction,
            @Param("areaId") Long areaId
    );

    @Query(value = """
    SELECT
        l.list_id AS id,
        l.title AS title,
        l.latitude AS latitude,
        l.longitude AS longitude,
        l.address_details AS addressDetails,
        l.price AS price,
        l.capacity AS capacity,
        l.beds AS beds,
        l.available_spots AS availableSpots,
        l.available_from AS availableFrom,
        l.type AS type,
        l.gender_restriction AS genderRestriction,
        l.area_id AS areaId,
        l.list_user_id AS listerId,
        a.area_name AS areaName,
        g.governate_name AS governateName,
        m.public_id AS coverPublicId,
        m.format AS coverFormat,
        CAST(NULL AS double precision) AS distanceKm
    FROM listing l
    LEFT JOIN area a ON a.area_id = l.area_id
    LEFT JOIN governate g ON g.governate_id = a.governate_id
    LEFT JOIN listing_media m ON m.list_id = l.list_id AND m.is_cover = TRUE
    WHERE l.status = 'APPROVED'
      AND l.is_hidden_by_ban = FALSE
      AND l.latitude IS NOT NULL
      AND l.longitude IS NOT NULL
      AND l.latitude BETWEEN :minLat AND :maxLat
      AND l.longitude BETWEEN :minLng AND :maxLng
      AND (CAST(:maxPrice AS numeric) IS NULL OR l.price <= CAST(:maxPrice AS numeric))
      AND (CAST(:minBeds AS integer) IS NULL OR l.beds >= CAST(:minBeds AS integer))
      AND (CAST(:genderRestriction AS varchar) IS NULL OR l.gender_restriction = CAST(:genderRestriction AS varchar))
      AND (CAST(:areaId AS bigint) IS NULL OR l.area_id = CAST(:areaId AS bigint))
    ORDER BY CASE WHEN l.available_spots > 0 THEN 0 ELSE 1 END, l.list_id DESC
    LIMIT 200
    """, nativeQuery = true)
    List<MapListingRow> findListingsInBounds(
            @Param("minLat") double minLat,
            @Param("maxLat") double maxLat,
            @Param("minLng") double minLng,
            @Param("maxLng") double maxLng,
            @Param("maxPrice") BigDecimal maxPrice,
            @Param("minBeds") Integer minBeds,
            @Param("genderRestriction") String genderRestriction,
            @Param("areaId") Long areaId
    );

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
        g.name, a.name, l.listUserId)
    from Listing l
    left join Area a on a.id = l.areaId
    left join Governate g on g.id = a.governateId
    where l.listId = :id
    """)
    Optional<ListingDetailsRow> findAdminDetailsById(@Param("id") Long id);

    @Query(value = """
        SELECT l.list_id         AS id,
               l.title           AS title,
               l.price           AS price,
               l.type            AS type,
               l.status          AS status,
               l.capacity        AS capacity,
               l.available_spots AS availableSpots,
               l.beds            AS beds,
               l.available_from  AS availableFrom,
               l.count_flags     AS countFlags,
               a.area_name       AS areaName,
               (SELECT m.public_id FROM listing_media m
                 WHERE m.list_id = l.list_id
                 ORDER BY m.is_cover DESC, m.position ASC LIMIT 1) AS coverPublicId,
               (SELECT m.format FROM listing_media m
                 WHERE m.list_id = l.list_id
                 ORDER BY m.is_cover DESC, m.position ASC LIMIT 1) AS coverFormat
          FROM listing l
          LEFT JOIN area a ON a.area_id = l.area_id
         WHERE l.list_user_id = :userId
           AND (CAST(:status AS VARCHAR) IS NULL OR l.status = CAST(:status AS VARCHAR))
         ORDER BY l.list_id DESC
        """,
        countQuery = """
        SELECT COUNT(*) FROM listing l
         WHERE l.list_user_id = :userId
           AND (CAST(:status AS VARCHAR) IS NULL OR l.status = CAST(:status AS VARCHAR))
        """,
            nativeQuery = true)
    Page<MyListingRow> findByLister(@Param("userId") Long userId,
                                    @Param("status") String status,
                                    Pageable pageable);
}