package com.rommies;

import com.rommies.config.SecurityConfig;
import com.rommies.controller.ListingController;
import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.ListingCardDto;
import com.rommies.dto.ListingFilterDto;
import com.rommies.dto.ListingResponse;
import com.rommies.dto.MapListingDto;
import com.rommies.enums.GenderRestriction;
import com.rommies.enums.ListingStatus;
import com.rommies.enums.ListingType;
import com.rommies.exception.GlobalExceptionHandler;
import com.rommies.exception.ListerNotVerifiedException;
import com.rommies.middleware.FirebaseAuthFilter;
import com.rommies.middleware.FirebaseIdentityProvider;
import com.rommies.repository.UserRepository;
import com.rommies.service.ListingService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ListingController.class)
@Import({SecurityConfig.class, FirebaseAuthFilter.class, GlobalExceptionHandler.class})
class ListingControllerTest {

  @Autowired MockMvc mockMvc;
  @MockitoBean ListingService listingService;
  @MockitoBean UserRepository userRepository;
  @MockitoBean FirebaseIdentityProvider firebaseIdentityProvider;

  private static final String VALID_JSON = """
      {"title":"Room in Smouha","longitude":29.9187,"latitude":31.2001,"price":3500,
       "capacity":3,"availableSpots":1,"type":"SHARED_ROOM","genderRestriction":"ANY"}
      """;

  private static Authentication authFor(String uid, String email, String authority) {
    return new UsernamePasswordAuthenticationToken(
            new AuthenticationDto(email, uid),
            null,
            List.of(new SimpleGrantedAuthority(authority)));
  }

  @Test
  void create_returns201WithLocation_whenVerifiedLister() throws Exception {
    ListingResponse response = new ListingResponse(10L, "Room in Smouha",
        BigDecimal.valueOf(3500), 3, 1, ListingType.SHARED_ROOM, ListingStatus.PENDING);
    when(listingService.createListing(any(), any(Authentication.class))).thenReturn(response);

    mockMvc.perform(post("/listings")
            .with(authentication(authFor("uid-lister-ok", "host@rommies.com", "LISTER")))
            .contentType(MediaType.APPLICATION_JSON).content(VALID_JSON))
        .andExpect(status().isCreated())
        .andExpect(header().string("Location", "/listings/10"))
        .andExpect(jsonPath("$.id").value(10))
        .andExpect(jsonPath("$.status").value("PENDING"));

    verify(listingService).createListing(any(), any(Authentication.class));
  }

  @Test
  void create_returns403WithCode_whenListerNotVerified() throws Exception {
    when(listingService.createListing(any(), any(Authentication.class)))
        .thenThrow(new ListerNotVerifiedException());

    mockMvc.perform(post("/listings")
            .with(authentication(authFor("uid-lister-pending", "pending@rommies.com", "LISTER")))
            .contentType(MediaType.APPLICATION_JSON).content(VALID_JSON))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("LISTER_NOT_VERIFIED"))
        .andExpect(jsonPath("$.message").isNotEmpty());
  }

  @Test
  void create_returns403_whenSeekerCallsListingsPath() throws Exception {
    mockMvc.perform(post("/listings")
            .with(authentication(authFor("uid-seeker", "seeker@rommies.com", "SEEKER")))
            .contentType(MediaType.APPLICATION_JSON).content(VALID_JSON))
        .andExpect(status().isForbidden());

    verifyNoInteractions(listingService);
  }

  @Test
  void create_returns403_whenSeekerCallsApiListingsPath() throws Exception {
    mockMvc.perform(post("/api/listings")
            .with(authentication(authFor("uid-seeker", "seeker@rommies.com", "SEEKER")))
            .contentType(MediaType.APPLICATION_JSON).content(VALID_JSON))
        .andExpect(status().isForbidden());

    verifyNoInteractions(listingService);
  }

  @Test
  void create_returns400_whenCapacityIsZero() throws Exception {
    mockMvc.perform(post("/listings")
            .with(authentication(authFor("uid-lister", "host@rommies.com", "LISTER")))
            .contentType(MediaType.APPLICATION_JSON)
            .content(VALID_JSON.replace("\"capacity\":3", "\"capacity\":0")))
        .andExpect(status().isBadRequest());
  }

  @Test
  void create_returns400_whenTypeIsUnknown() throws Exception {
    mockMvc.perform(post("/listings")
            .with(authentication(authFor("uid-lister", "host@rommies.com", "LISTER")))
            .contentType(MediaType.APPLICATION_JSON)
            .content(VALID_JSON.replace("SHARED_ROOM", "CASTLE")))
        .andExpect(status().isBadRequest());
  }

  @Test
  void nearby_returnsMatchingMapListings() throws Exception {
    MapListingDto dto = new MapListingDto(
        1L, "Shared room near Engineering Faculty",
        BigDecimal.valueOf(31.2001), BigDecimal.valueOf(29.9187),
        "Camp Caesar", BigDecimal.valueOf(2500), 2, 2, 2, true, null,
        ListingType.SHARED_ROOM, GenderRestriction.ANY, 1L, "Camp Caesar", "Alexandria",
        "listings/1/cover", "https://res.cloudinary.com/demo/image/upload/listings/1/cover.jpg", 0.42, 2L, null, 0L
    );
    when(listingService.getNearbyListings(31.20, 29.92, 5.0, BigDecimal.valueOf(3000), null, null, null))
        .thenReturn(List.of(dto));

    mockMvc.perform(get("/api/listings/nearby")
            .param("lat", "31.20")
            .param("lng", "29.92")
            .param("radiusKm", "5")
            .param("maxPrice", "3000"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].id").value(1))
        .andExpect(jsonPath("$[0].listerId").value(2))
        .andExpect(jsonPath("$[0].coverPublicId").value("listings/1/cover"))
        .andExpect(jsonPath("$[0].distanceKm").value(0.42));
  }

  @Test
  void bounds_returnsListingsInViewport() throws Exception {
    MapListingDto dto = new MapListingDto(
        2L, "Private room in Smouha",
        BigDecimal.valueOf(31.2150), BigDecimal.valueOf(29.9400),
        "Smouha", BigDecimal.valueOf(3800), 1, 1, 1, true, null,
        ListingType.PRIVATE_ROOM, GenderRestriction.FEMALE, 2L, "Smouha", "Alexandria",
        "listings/2/cover", null, null, 2L, null, 0L
    );
    when(listingService.getListingsInBounds(31.18, 31.24, 29.88, 29.98, null, null, GenderRestriction.FEMALE, null))
        .thenReturn(List.of(dto));

    mockMvc.perform(get("/api/listings/bounds")
            .param("minLat", "31.18")
            .param("maxLat", "31.24")
            .param("minLng", "29.88")
            .param("maxLng", "29.98")
            .param("genderRestriction", "FEMALE"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].id").value(2))
        .andExpect(jsonPath("$[0].genderRestriction").value("FEMALE"));
  }

  // ---------- SCRUM-62: searchListings ----------

  @Test
  @WithMockUser(username = "7")
  void getListings_bindsAllFiltersAndReturnsPagedCards() throws Exception {
    ListingCardDto card = new ListingCardDto(
        1L, "Shared room near Engineering Faculty", BigDecimal.valueOf(2500), 2, 2,
        2, true, LocalDate.of(2026, 12, 1), ListingType.SHARED_ROOM, GenderRestriction.ANY,
        "Alexandria", "Camp Caesar", "https://res.cloudinary.com/demo/image/upload/listings/1/cover.jpg", 2L, null, 0L
    );
    when(listingService.searchListings(any(ListingFilterDto.class)))
        .thenReturn(new PageImpl<>(List.of(card), PageRequest.of(1, 6), 1));

    mockMvc.perform(get("/listings")
            .param("minPrice", "2000")
            .param("maxPrice", "4000")
            .param("areaId", "1")
            .param("type", "SHARED_ROOM")
            .param("minBeds", "2")
            .param("moveInDate", "2026-12-20")
            .param("genderRestriction", "ANY")
            .param("page", "1")
            .param("size", "6"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[0].id").value(1))
        .andExpect(jsonPath("$.content[0].title").value("Shared room near Engineering Faculty"))
        .andExpect(jsonPath("$.content[0].type").value("SHARED_ROOM"));

    ArgumentCaptor<ListingFilterDto> captor = ArgumentCaptor.forClass(ListingFilterDto.class);
    verify(listingService).searchListings(captor.capture());
    ListingFilterDto dto = captor.getValue();
    assertThat(dto.getMinPrice()).isEqualByComparingTo("2000");
    assertThat(dto.getMaxPrice()).isEqualByComparingTo("4000");
    assertThat(dto.getAreaId()).isEqualTo(1L);
    assertThat(dto.getType()).isEqualTo(ListingType.SHARED_ROOM);
    assertThat(dto.getMinBeds()).isEqualTo(2);
    assertThat(dto.getMoveInDate()).isEqualTo(LocalDate.of(2026, 12, 20));
    assertThat(dto.getGenderRestriction()).isEqualTo(GenderRestriction.ANY);
    assertThat(dto.getPage()).isEqualTo(1);
    assertThat(dto.getSize()).isEqualTo(6);
  }

  @Test
  @WithMockUser(username = "7")
  void getListings_bindsSingleFilter() throws Exception {
    when(listingService.searchListings(any(ListingFilterDto.class)))
        .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 12), 0));

    mockMvc.perform(get("/listings").param("areaId", "2"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content").isEmpty());

    ArgumentCaptor<ListingFilterDto> captor = ArgumentCaptor.forClass(ListingFilterDto.class);
    verify(listingService).searchListings(captor.capture());
    ListingFilterDto dto = captor.getValue();
    assertThat(dto.getAreaId()).isEqualTo(2L);
    assertThat(dto.getMinPrice()).isNull();
    assertThat(dto.getMaxPrice()).isNull();
    assertThat(dto.getType()).isNull();
    assertThat(dto.getMinBeds()).isNull();
    assertThat(dto.getMoveInDate()).isNull();
    assertThat(dto.getGenderRestriction()).isNull();
  }

  @Test
  @WithMockUser(username = "7")
  void getListings_usesDefaultPagination_whenNoFiltersProvided() throws Exception {
    when(listingService.searchListings(any(ListingFilterDto.class)))
        .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 12), 0));

    mockMvc.perform(get("/listings"))
        .andExpect(status().isOk());

    ArgumentCaptor<ListingFilterDto> captor = ArgumentCaptor.forClass(ListingFilterDto.class);
    verify(listingService).searchListings(captor.capture());
    assertThat(captor.getValue().getPage()).isEqualTo(0);
    assertThat(captor.getValue().getSize()).isEqualTo(12);
  }

  @Test
  @WithMockUser(username = "7")
  void getListings_returns400_whenServiceRejectsFilter() throws Exception {
    when(listingService.searchListings(any(ListingFilterDto.class)))
        .thenThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "minPrice cannot be greater than maxPrice"));

    mockMvc.perform(get("/listings")
            .param("minPrice", "6000")
            .param("maxPrice", "5000"))
        .andExpect(status().isBadRequest());
  }
}