package com.rommies;

import com.rommies.dto.ListingResponse;
import com.rommies.entity.Listing;
import com.rommies.service.ListingService;
import com.rommies.enums.ListingStatus;
import com.rommies.mapper.ListingMapper;
import com.rommies.repository.ListingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ListingServiceTest {

  @Mock ListingRepository listingRepository;
  private ListingService listingService;

  @BeforeEach
  void setUp() {
    listingService = new ListingService(listingRepository, new ListingMapper());
  }

  @Test
  void createListing_setsOwnerPendingStatusAndZeroFlags() {
    when(listingRepository.save(any(Listing.class))).thenAnswer(inv -> {
      Listing l = inv.getArgument(0);
      l.setId(10L);
      return l;
    });

    ListingResponse response = listingService.createListing(ListingTestData.validRequest(), 7);

    ArgumentCaptor<Listing> captor = ArgumentCaptor.forClass(Listing.class);
    verify(listingRepository).save(captor.capture());
    assertThat(captor.getValue().getListerId()).isEqualTo(7);
    assertThat(captor.getValue().getStatus()).isEqualTo(ListingStatus.PENDING);
    assertThat(captor.getValue().getCountFlags()).isZero();
    assertThat(response.id()).isEqualTo(10L);
  }

  @Test
  void assertOwner_throwsNotFound_whenListingMissing() {
    when(listingRepository.findById(99L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> listingService.assertOwner(99L, 7))
        .isInstanceOfSatisfying(ResponseStatusException.class,
            e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
  }

  @Test
  void assertOwner_throwsForbidden_whenUserIsNotOwner() {
    Listing listing = new Listing();
    listing.setListerId(5);
    when(listingRepository.findById(1L)).thenReturn(Optional.of(listing));

    assertThatThrownBy(() -> listingService.assertOwner(1L, 7))
        .isInstanceOfSatisfying(ResponseStatusException.class,
            e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));
  }

  @Test
  void assertOwner_passes_whenUserIsOwner() {
    Listing listing = new Listing();
    listing.setListerId(7);
    when(listingRepository.findById(1L)).thenReturn(Optional.of(listing));

    assertThatCode(() -> listingService.assertOwner(1L, 7)).doesNotThrowAnyException();
  }
}