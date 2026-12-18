package com.rommies;

import com.rommies.dto.ListingCardDto;
import com.rommies.dto.ListingCardRow;
import com.rommies.dto.ListingDetailsDto;
import com.rommies.dto.ListingFilterDto;
import com.rommies.entity.ListingMedia;
import com.rommies.entity.Listing;
import com.rommies.enums.GenderRestriction;
import com.rommies.enums.ListingType;
import com.rommies.mapper.ListingMapper;
import com.rommies.repository.ListingMediaRepository;
import com.rommies.repository.ListingRepository;
import com.rommies.service.ListingService;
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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ListingServiceTest {

  @Mock ListingRepository listingRepository;
  @Mock ListingMediaRepository listingMediaRepository;
  private ListingService listingService;

  @BeforeEach
  void setUp() {
    listingService = new ListingService(
            listingRepository, listingMediaRepository, new ListingMapper("test-cloud"));
  }

  // ---------- assertOwner ----------
  // The ownership check is commented out in ListingService for now,
  // so only the "listing exists" behaviour can be tested.

  @Test
  void assertOwner_throwsNotFound_whenListingMissing() {
    when(listingRepository.findById(99L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> listingService.assertOwner(99L, 11L))
            .isInstanceOfSatisfying(ResponseStatusException.class,
                    e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
  }

  @Test
  void assertOwner_passes_whenListingExists() {
    when(listingRepository.findById(1L)).thenReturn(Optional.of(new Listing()));

    assertThatCode(() -> listingService.assertOwner(1L, 22L)).doesNotThrowAnyException();
  }

  // ---------- getHomeListings ----------

  @Test
  void getHomeListings_mapsRowsToCards() {
    ListingCardRow row = ListingTestData.cardRow(2);
    when(listingRepository.findHomeListings(any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of(row)));

    Page<ListingCardDto> result = listingService.getHomeListings(0, 10);

    assertThat(result.getContent()).hasSize(1);
    ListingCardDto card = result.getContent().get(0);
    assertThat(card.id()).isEqualTo(row.id());
    assertThat(card.title()).isEqualTo(row.title());
    assertThat(card.available()).isTrue();
    assertThat(card.coverUrl())
            .isEqualTo("https://res.cloudinary.com/test-cloud/image/upload/rooms/a1.jpg");
  }

  @Test
  void getHomeListings_clampsNegativePageAndOversizedSize() {
    when(listingRepository.findHomeListings(any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of()));

    listingService.getHomeListings(-5, 500);

    ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
    verify(listingRepository).findHomeListings(captor.capture());
    assertThat(captor.getValue().getPageNumber()).isZero();
    assertThat(captor.getValue().getPageSize()).isEqualTo(50);
  }

  @Test
  void getHomeListings_clampsSizeBelowOneToOne() {
    when(listingRepository.findHomeListings(any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of()));

    listingService.getHomeListings(0, 0);

    ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
    verify(listingRepository).findHomeListings(captor.capture());
    assertThat(captor.getValue().getPageSize()).isEqualTo(1);
  }

  // ---------- getListingDetails ----------

  @Test
  void getListingDetails_throwsNotFound_whenListingMissing() {
    when(listingRepository.findDetailsById(99L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> listingService.getListingDetails(99L))
            .isInstanceOfSatisfying(ResponseStatusException.class,
                    e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
  }

  @Test
  void getListingDetails_returnsDetailsWithImageUrls() {
    ListingMedia media = new ListingMedia();
    media.setPublicId("rooms/a1");
    media.setFormat("jpg");
    when(listingRepository.findDetailsById(5L)).thenReturn(Optional.of(ListingTestData.detailsRow()));
    when(listingMediaRepository.findByListIdOrderByCoverDescPositionAsc(5L))
            .thenReturn(List.of(media));

    ListingDetailsDto dto = listingService.getListingDetails(5L);

    assertThat(dto.title()).isEqualTo("Room in Smouha");
    assertThat(dto.imageUrls())
            .containsExactly("https://res.cloudinary.com/test-cloud/image/upload/rooms/a1.jpg");
  }

  // ---------- SCRUM-62: searchListings ----------

  @Test
  void searchListings_mapsFilteredRowsToCards_andPassesFilterToRepo() {
    ListingCardRow row = ListingTestData.cardRow(1);
    ListingFilterDto filter = new ListingFilterDto(
            BigDecimal.valueOf(2000),
            BigDecimal.valueOf(4000),
            2L,
            ListingType.SHARED_ROOM,
            2,
            LocalDate.of(2026, 12, 31),
            GenderRestriction.ANY,
            0,
            12
    );
    when(listingRepository.findFilteredListings(any(ListingFilterDto.class), any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of(row)));

    Page<ListingCardDto> result = listingService.searchListings(filter);

    assertThat(result.getContent()).hasSize(1);
    assertThat(result.getContent().get(0).id()).isEqualTo(row.id());
    assertThat(result.getContent().get(0).coverUrl())
            .isEqualTo("https://res.cloudinary.com/test-cloud/image/upload/rooms/a1.jpg");

    ArgumentCaptor<ListingFilterDto> filterCaptor = ArgumentCaptor.forClass(ListingFilterDto.class);
    ArgumentCaptor<Pageable> pageCaptor = ArgumentCaptor.forClass(Pageable.class);
    verify(listingRepository).findFilteredListings(filterCaptor.capture(), pageCaptor.capture());
    assertThat(filterCaptor.getValue()).isSameAs(filter);
    assertThat(pageCaptor.getValue().getPageNumber()).isEqualTo(0);
    assertThat(pageCaptor.getValue().getPageSize()).isEqualTo(12);
  }

  @Test
  void searchListings_usesDefaultPagination_whenFilterIsNull() {
    when(listingRepository.findFilteredListings(any(ListingFilterDto.class), any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of()));

    listingService.searchListings(null);

    ArgumentCaptor<Pageable> pageCaptor = ArgumentCaptor.forClass(Pageable.class);
    verify(listingRepository).findFilteredListings(any(ListingFilterDto.class), pageCaptor.capture());
    assertThat(pageCaptor.getValue().getPageNumber()).isEqualTo(0);
    assertThat(pageCaptor.getValue().getPageSize()).isEqualTo(12);
  }

  @Test
  void searchListings_clampsNegativePageAndOversizedSize() {
    ListingFilterDto filter = new ListingFilterDto();
    filter.setPage(-3);
    filter.setSize(200);
    when(listingRepository.findFilteredListings(any(ListingFilterDto.class), any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of()));

    listingService.searchListings(filter);

    ArgumentCaptor<Pageable> pageCaptor = ArgumentCaptor.forClass(Pageable.class);
    verify(listingRepository).findFilteredListings(any(ListingFilterDto.class), pageCaptor.capture());
    assertThat(pageCaptor.getValue().getPageNumber()).isZero();
    assertThat(pageCaptor.getValue().getPageSize()).isEqualTo(50);
  }

  @Test
  void searchListings_clampsSizeBelowOneToOne() {
    ListingFilterDto filter = new ListingFilterDto();
    filter.setPage(0);
    filter.setSize(0);
    when(listingRepository.findFilteredListings(any(ListingFilterDto.class), any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of()));

    listingService.searchListings(filter);

    ArgumentCaptor<Pageable> pageCaptor = ArgumentCaptor.forClass(Pageable.class);
    verify(listingRepository).findFilteredListings(any(ListingFilterDto.class), pageCaptor.capture());
    assertThat(pageCaptor.getValue().getPageSize()).isEqualTo(1);
  }

  @Test
  void searchListings_throwsBadRequest_whenMinPriceGreaterThanMaxPrice() {
    ListingFilterDto filter = new ListingFilterDto();
    filter.setMinPrice(BigDecimal.valueOf(6000));
    filter.setMaxPrice(BigDecimal.valueOf(5000));

    assertThatThrownBy(() -> listingService.searchListings(filter))
            .isInstanceOfSatisfying(ResponseStatusException.class,
                    e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    verifyNoInteractions(listingRepository);
  }

  @Test
  void searchListings_throwsBadRequest_whenMinPriceIsNegative() {
    ListingFilterDto filter = new ListingFilterDto();
    filter.setMinPrice(BigDecimal.valueOf(-100));

    assertThatThrownBy(() -> listingService.searchListings(filter))
            .isInstanceOfSatisfying(ResponseStatusException.class,
                    e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    verifyNoInteractions(listingRepository);
  }

  @Test
  void searchListings_throwsBadRequest_whenMaxPriceIsNegative() {
    ListingFilterDto filter = new ListingFilterDto();
    filter.setMaxPrice(BigDecimal.valueOf(-50));

    assertThatThrownBy(() -> listingService.searchListings(filter))
            .isInstanceOfSatisfying(ResponseStatusException.class,
                    e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    verifyNoInteractions(listingRepository);
  }

  @Test
  void searchListings_throwsBadRequest_whenMinBedsIsNegative() {
    ListingFilterDto filter = new ListingFilterDto();
    filter.setMinBeds(-1);

    assertThatThrownBy(() -> listingService.searchListings(filter))
            .isInstanceOfSatisfying(ResponseStatusException.class,
                    e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    verifyNoInteractions(listingRepository);
  }
}