package com.rommies.service;

import com.rommies.ListingTestData;
import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.ListingCardDto;
import com.rommies.dto.ListingCardRow;
import com.rommies.dto.ListingDetailsDto;
import com.rommies.entity.Listing;
import com.rommies.entity.ListingMedia;
import com.rommies.entity.User;
import com.rommies.enums.ListingStatus;
import com.rommies.enums.Role;
import com.rommies.mapper.ListingMapper;
import com.rommies.repository.FavoriteRepository;
import com.rommies.repository.ListingMediaRepository;
import com.rommies.repository.ListingRatingRepository;
import com.rommies.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FavoriteServiceTest {

    @Mock UserRepository userRepository;
    @Mock FavoriteRepository favoriteRepository;
    @Mock ListingMediaRepository listingMediaRepository;
    @Mock ListingRatingRepository listingRatingRepository;

    private FavoriteService favoriteService;
    private AuthenticationDto authDto;
    private User user;

    @BeforeEach
    void setUp() {
        favoriteService = new FavoriteService(
                userRepository,
                favoriteRepository,
                listingMediaRepository,
                listingRatingRepository,
                new ListingMapper("test-cloud"));
        authDto = new AuthenticationDto("seeker@example.com", "uid_seeker");
        user = new User(5L, "uid_seeker", "seeker", "seeker@example.com", Role.SEEKER, null, null);
    }

    @Test
    void getFavoriteListings_throwsUnauthorized_whenPrincipalIsNull() {
        assertThatThrownBy(() -> favoriteService.getFavoriteListings(null, 0, 12))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    void getFavoriteListings_throwsNotFound_whenUserMissing() {
        when(userRepository.findByFirebaseUid("uid_seeker")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> favoriteService.getFavoriteListings(authDto, 0, 12))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void getFavoriteListings_mapsRowsToCardsAndClampsPageable() {
        ListingCardRow row = ListingTestData.cardRow(2);
        when(userRepository.findByFirebaseUid("uid_seeker")).thenReturn(Optional.of(user));
        when(favoriteRepository.findFavoriteListings(eq(5L), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(row)));

        Page<ListingCardDto> result = favoriteService.getFavoriteListings(authDto, -1, 100);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(favoriteRepository).findFavoriteListings(eq(5L), captor.capture());
        assertThat(captor.getValue().getPageNumber()).isZero();
        assertThat(captor.getValue().getPageSize()).isEqualTo(50);

        assertThat(result.getContent()).hasSize(1);
        ListingCardDto card = result.getContent().get(0);
        assertThat(card.id()).isEqualTo(row.id());
        assertThat(card.title()).isEqualTo(row.title());
        assertThat(card.available()).isTrue();
        assertThat(card.coverUrl())
                .isEqualTo("https://res.cloudinary.com/test-cloud/image/upload/rooms/a1.jpg");
    }

    @Test
    void getFavoriteListingDetails_returnsDetailsWithImageUrls() {
        ListingMedia media = new ListingMedia();
        media.setPublicId("rooms/a1");
        media.setFormat("jpg");
        when(userRepository.findByFirebaseUid("uid_seeker")).thenReturn(Optional.of(user));
        when(favoriteRepository.findFavoriteDetailsById(5L, 1L))
                .thenReturn(Optional.of(ListingTestData.detailsRow()));
        when(listingMediaRepository.findByListIdOrderByCoverDescPositionAsc(1L))
                .thenReturn(List.of(media));

        ListingDetailsDto dto = favoriteService.getFavoriteListingDetails(authDto, 1L);

        assertThat(dto.id()).isEqualTo(1L);
        assertThat(dto.title()).isEqualTo("Room in Smouha");
        assertThat(dto.imageUrls())
                .containsExactly("https://res.cloudinary.com/test-cloud/image/upload/rooms/a1.jpg");
    }

    @Test
    void getFavoriteListingDetails_throwsNotFound_whenNotFavoritedOrUnavailable() {
        when(userRepository.findByFirebaseUid("uid_seeker")).thenReturn(Optional.of(user));
        when(favoriteRepository.findFavoriteDetailsById(5L, 99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> favoriteService.getFavoriteListingDetails(authDto, 99L))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void getFavoriteListingIds_returnsUserFavoriteIds() {
        when(userRepository.findByFirebaseUid("uid_seeker")).thenReturn(Optional.of(user));
        when(favoriteRepository.findFavoriteListingIds(5L)).thenReturn(List.of(3L, 1L));

        List<Long> ids = favoriteService.getFavoriteListingIds(authDto);

        assertThat(ids).containsExactly(3L, 1L);
    }

    @Test
    void saveFavorite_persistsFavorite_whenListingExistsAndNotYetSaved() {
        Listing listing = new Listing();
        listing.setListId(1L);
        listing.setStatus(ListingStatus.APPROVED);
        when(userRepository.findByFirebaseUid("uid_seeker")).thenReturn(Optional.of(user));
        when(favoriteRepository.findById(1L)).thenReturn(Optional.of(listing));

        favoriteService.saveFavorite(authDto, 1L);

        assertThat(user.getFavoriteListings()).containsExactly(listing);
        verify(userRepository).save(user);
    }

    @Test
    void saveFavorite_isIdempotent_whenAlreadySaved() {
        Listing existingFavorite = new Listing();
        existingFavorite.setListId(1L);
        existingFavorite.setStatus(ListingStatus.APPROVED);
        user.getFavoriteListings().add(existingFavorite);

        Listing listing = new Listing();
        listing.setListId(1L);
        listing.setStatus(ListingStatus.APPROVED);
        when(userRepository.findByFirebaseUid("uid_seeker")).thenReturn(Optional.of(user));
        when(favoriteRepository.findById(1L)).thenReturn(Optional.of(listing));

        favoriteService.saveFavorite(authDto, 1L);

        verify(userRepository, never()).save(any());
    }

    @Test
    void saveFavorite_throwsNotFound_whenListingMissingOrDeclined() {
        when(userRepository.findByFirebaseUid("uid_seeker")).thenReturn(Optional.of(user));
        when(favoriteRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> favoriteService.saveFavorite(authDto, 99L))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));

        Listing declined = new Listing();
        declined.setListId(2L);
        declined.setStatus(ListingStatus.DECLINED);
        when(favoriteRepository.findById(2L)).thenReturn(Optional.of(declined));

        assertThatThrownBy(() -> favoriteService.saveFavorite(authDto, 2L))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void saveFavorite_throwsNotFound_whenListingWasHiddenByBan() {
        Listing hidden = new Listing();
        hidden.setListId(3L);
        hidden.setStatus(ListingStatus.APPROVED);
        hidden.setHiddenByBan(true);
        when(userRepository.findByFirebaseUid("uid_seeker")).thenReturn(Optional.of(user));
        when(favoriteRepository.findById(3L)).thenReturn(Optional.of(hidden));

        assertThatThrownBy(() -> favoriteService.saveFavorite(authDto, 3L))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
        verify(userRepository, never()).save(any());
    }

    @Test
    void deleteFavorite_deletesWhenPresent() {
        Listing listing = new Listing();
        listing.setListId(1L);
        user.getFavoriteListings().add(listing);
        when(userRepository.findByFirebaseUid("uid_seeker")).thenReturn(Optional.of(user));

        favoriteService.deleteFavorite(authDto, 1L);

        assertThat(user.getFavoriteListings()).isEmpty();
        verify(userRepository).save(user);
    }

    @Test
    void deleteFavorite_throwsNotFound_whenMissing() {
        when(userRepository.findByFirebaseUid("uid_seeker")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> favoriteService.deleteFavorite(authDto, 99L))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
        verify(userRepository, never()).save(any());
    }
}
