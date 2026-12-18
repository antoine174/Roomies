package com.rommies.repository;

import com.rommies.dto.ListingCardRow;
import com.rommies.dto.ListingFilterDto;
import com.rommies.entity.Listing;
import com.rommies.entity.User;
import com.rommies.enums.GenderRestriction;
import com.rommies.enums.ListingStatus;
import com.rommies.enums.ListingType;
import com.rommies.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class ListingRepositoryTest {

    @Autowired
    private ListingRepository listingRepository;

    @Autowired
    private UserRepository userRepository;

    private Long listerId;
    private Listing campCaesarShared;
    private Listing smouhaPrivate;
    private Listing campCaesarApartment;

    @BeforeEach
    void setUp() {
        String unique = UUID.randomUUID().toString();
        User lister = new User();
        lister.setFirebaseUid("listing-filter-test-" + unique);
        lister.setUsername("listing-filter-test-" + unique);
        lister.setEmail(unique + "@example.com");
        lister.setRole(Role.LISTER);
        listerId = userRepository.saveAndFlush(lister).getId();

        campCaesarShared = saveListing(
                "Camp Caesar Shared", 1L, 2500, ListingType.SHARED_ROOM,
                2, LocalDate.of(2026, 12, 1), GenderRestriction.ANY, ListingStatus.APPROVED, false
        );
        smouhaPrivate = saveListing(
                "Smouha Private", 2L, 4000, ListingType.PRIVATE_ROOM,
                1, LocalDate.of(2026, 12, 20), GenderRestriction.FEMALE, ListingStatus.APPROVED, false
        );
        campCaesarApartment = saveListing(
                "Camp Caesar Apartment", 1L, 7000, ListingType.APARTMENT,
                3, LocalDate.of(2027, 1, 15), GenderRestriction.MALE, ListingStatus.APPROVED, false
        );
        // Should never appear in seeker search results
        saveListing(
                "Pending Listing", 1L, 2500, ListingType.SHARED_ROOM,
                2, LocalDate.of(2026, 12, 1), GenderRestriction.ANY, ListingStatus.PENDING, false
        );
        saveListing(
                "Banned Listing", 1L, 2500, ListingType.SHARED_ROOM,
                2, LocalDate.of(2026, 12, 1), GenderRestriction.ANY, ListingStatus.APPROVED, true
        );
    }

    @Test
    void findFilteredListings_withNoFilters_returnsOnlyApprovedAndVisibleListings() {
        List<Long> ids = searchIds(new ListingFilterDto());

        assertThat(ids).containsExactlyInAnyOrder(
                campCaesarShared.getListId(),
                smouhaPrivate.getListId(),
                campCaesarApartment.getListId()
        );
    }

    @Test
    void findFilteredListings_filtersByBudgetRange() {
        ListingFilterDto filter = new ListingFilterDto();
        filter.setMinPrice(BigDecimal.valueOf(3000));
        filter.setMaxPrice(BigDecimal.valueOf(5000));

        assertThat(searchIds(filter)).containsExactly(smouhaPrivate.getListId());
    }

    @Test
    void findFilteredListings_filtersByArea() {
        ListingFilterDto filter = new ListingFilterDto();
        filter.setAreaId(2L);

        assertThat(searchIds(filter)).containsExactly(smouhaPrivate.getListId());
    }

    @Test
    void findFilteredListings_filtersByType() {
        ListingFilterDto filter = new ListingFilterDto();
        filter.setType(ListingType.APARTMENT);

        assertThat(searchIds(filter)).containsExactly(campCaesarApartment.getListId());
    }

    @Test
    void findFilteredListings_filtersByMinBeds() {
        ListingFilterDto filter = new ListingFilterDto();
        filter.setMinBeds(2);

        assertThat(searchIds(filter)).containsExactlyInAnyOrder(
                campCaesarShared.getListId(),
                campCaesarApartment.getListId()
        );
    }

    @Test
    void findFilteredListings_filtersByMoveInDate() {
        ListingFilterDto filter = new ListingFilterDto();
        filter.setMoveInDate(LocalDate.of(2026, 12, 20));

        assertThat(searchIds(filter)).containsExactlyInAnyOrder(
                campCaesarShared.getListId(),
                smouhaPrivate.getListId()
        );
    }

    @Test
    void findFilteredListings_filtersByGenderRestriction() {
        ListingFilterDto filter = new ListingFilterDto();
        filter.setGenderRestriction(GenderRestriction.FEMALE);

        assertThat(searchIds(filter)).containsExactly(smouhaPrivate.getListId());
    }

    @Test
    void findFilteredListings_filtersByAllCriteriaCombined() {
        ListingFilterDto filter = new ListingFilterDto();
        filter.setMinPrice(BigDecimal.valueOf(2000));
        filter.setMaxPrice(BigDecimal.valueOf(3000));
        filter.setAreaId(1L);
        filter.setType(ListingType.SHARED_ROOM);
        filter.setMinBeds(2);
        filter.setMoveInDate(LocalDate.of(2026, 12, 10));
        filter.setGenderRestriction(GenderRestriction.ANY);

        assertThat(searchIds(filter)).containsExactly(campCaesarShared.getListId());
    }

    @Test
    void findFilteredListings_returnsEmpty_whenNoListingMatches() {
        ListingFilterDto filter = new ListingFilterDto();
        filter.setAreaId(2L);
        filter.setGenderRestriction(GenderRestriction.MALE);

        assertThat(searchIds(filter)).isEmpty();
    }

    private List<Long> searchIds(ListingFilterDto filter) {
        return listingRepository.findFilteredListings(filter, PageRequest.of(0, 100))
                .getContent()
                .stream()
                .filter(row -> listerId.equals(row.listerId()))
                .map(ListingCardRow::id)
                .toList();
    }

    private Listing saveListing(
            String title,
            Long areaId,
            int price,
            ListingType type,
            int beds,
            LocalDate availableFrom,
            GenderRestriction gender,
            ListingStatus status,
            boolean hiddenByBan
    ) {
        Listing listing = new Listing();
        listing.setTitle(title);
        listing.setLongitude(new BigDecimal("29.918700"));
        listing.setLatitude(new BigDecimal("31.200100"));
        listing.setListUserId(listerId);
        listing.setAreaId(areaId);
        listing.setPrice(BigDecimal.valueOf(price));
        listing.setCapacity(3);
        listing.setAvailableSpots(2);
        listing.setBeds(beds);
        listing.setAvailableFrom(availableFrom);
        listing.setType(type);
        listing.setGenderRestriction(gender);
        listing.setStatus(status);
        listing.setHiddenByBan(hiddenByBan);
        return listingRepository.saveAndFlush(listing);
    }
}