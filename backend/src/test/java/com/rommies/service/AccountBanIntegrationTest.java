package com.rommies.service;

import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.BanAccountRequestDto;
import com.rommies.entity.Listing;
import com.rommies.entity.ModerationAuditLog;
import com.rommies.entity.User;
import com.rommies.enums.AccountStatus;
import com.rommies.enums.BanDesignation;
import com.rommies.enums.GenderRestriction;
import com.rommies.enums.ListingStatus;
import com.rommies.enums.ListingType;
import com.rommies.enums.Role;
import com.rommies.repository.FavoriteRepository;
import com.rommies.repository.ListingRepository;
import com.rommies.repository.ModerationAuditLogRepository;
import com.rommies.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class AccountBanIntegrationTest {

    @Autowired
    private AccountBanService accountBanService;

    @Autowired
    private ListingRepository listingRepository;

    @Autowired
    private FavoriteRepository favoriteRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ModerationAuditLogRepository auditLogRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void banHidesListingsFromPublicQueriesAndPersistsAuditMetadata() {
        User admin = createUser(Role.ADMIN);
        User lister = createUser(Role.LISTER);
        User seeker = createUser(Role.SEEKER);
        Listing listing = listingRepository.saveAndFlush(createApprovedListing(lister.getId()));
        seeker.getFavoriteListings().add(listing);
        userRepository.saveAndFlush(seeker);

        var result = accountBanService.banAccount(
                lister.getId(),
                new AuthenticationDto(admin.getEmail(), admin.getFirebaseUid()),
                new BanAccountRequestDto(BanDesignation.SCAMMER, "Confirmed scam listing", null));
        entityManager.flush();
        entityManager.clear();

        assertEquals(1, result.hiddenListingsCount());
        Listing persistedListing = listingRepository.findById(listing.getListId()).orElseThrow();
        User persistedLister = userRepository.findById(lister.getId()).orElseThrow();
        assertEquals(AccountStatus.BANNED_SCAMMER, persistedLister.getAccountStatus());
        assertEquals(1, persistedLister.getTokenVersion());
        assertTrue(persistedListing.isHiddenByBan());
        assertEquals(ListingStatus.APPROVED, persistedListing.getStatus());
        assertTrue(listingRepository.findDetailsById(listing.getListId()).isEmpty());
        assertFalse(listingRepository.findHomeListings(PageRequest.of(0, 100)).getContent().stream()
                .anyMatch(card -> card.id().equals(listing.getListId())));
        assertFalse(listingRepository.findListingsInBounds(
                        -90, 90, -180, 180, null, null, null, null).stream()
                .anyMatch(row -> row.getId().equals(listing.getListId())));
        assertTrue(favoriteRepository.findFavoriteDetailsById(seeker.getId(), listing.getListId()).isEmpty());
        assertFalse(favoriteRepository.findFavoriteListingIds(seeker.getId()).contains(listing.getListId()));

        var auditPage = auditLogRepository.findByAdminId(admin.getId(), PageRequest.of(0, 20));
        ModerationAuditLog audit = auditPage.getContent().stream()
                .filter(row -> row.getTargetEntityId().equals(lister.getId()))
                .findFirst()
                .orElseThrow();
        assertEquals("LISTER_MARKED_SCAMMER", audit.getActionType());
        assertEquals("Confirmed scam listing", audit.getReason());
        assertEquals(1, audit.getMetadataJson().get("hiddenListingCount"));
    }

    private User createUser(Role role) {
        String unique = UUID.randomUUID().toString();
        User user = new User();
        user.setFirebaseUid("account-ban-" + unique);
        user.setUsername("account-ban-" + unique);
        user.setEmail(unique + "@example.com");
        user.setRole(role);
        return userRepository.saveAndFlush(user);
    }

    private Listing createApprovedListing(Long ownerId) {
        Listing listing = new Listing();
        listing.setTitle("Listing to hide");
        listing.setLongitude(new BigDecimal("31.200100"));
        listing.setLatitude(new BigDecimal("29.918700"));
        listing.setListUserId(ownerId);
        listing.setPrice(new BigDecimal("2500.00"));
        listing.setCapacity(2);
        listing.setBeds(1);
        listing.setAvailableSpots(1);
        listing.setType(ListingType.PRIVATE_ROOM);
        listing.setGenderRestriction(GenderRestriction.ANY);
        listing.setStatus(ListingStatus.APPROVED);
        return listing;
    }
}
