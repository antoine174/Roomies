package com.rommies;

import com.rommies.dto.ListingResponse;
import com.rommies.dto.MapListingDto;
import com.rommies.enums.GenderRestriction;
import com.rommies.enums.ListingStatus;
import com.rommies.enums.ListingType;
import com.rommies.middleware.FirebaseIdentityProvider;
import com.rommies.repository.UserRepository;
import com.rommies.service.ListingService;
import com.rommies.controller.ListingController;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ListingController.class)
class ListingControllerTest {

  @Autowired MockMvc mockMvc;
  @MockitoBean ListingService listingService;   // @MockitoBean on Spring Boot 3.4+
  @MockitoBean UserRepository userRepository;
  @MockitoBean FirebaseIdentityProvider firebaseIdentityProvider;

  private static final String VALID_JSON = """
      {"title":"Room in Smouha","longitude":29.9187,"latitude":31.2001,"price":3500,
       "capacity":3,"availableSpots":1,"type":"SHARED_ROOM","genderRestriction":"ANY"}
      """;

  @Test
  @WithMockUser(username = "7")
  void create_returns201WithLocation() throws Exception {
    ListingResponse response = new ListingResponse(10L, "Room in Smouha",
        BigDecimal.valueOf(3500), 3, 1, ListingType.SHARED_ROOM, ListingStatus.PENDING);
    when(listingService.createListing(any(), eq(7L))).thenReturn(response);

    mockMvc.perform(post("/listings").with(csrf())
            .contentType(MediaType.APPLICATION_JSON).content(VALID_JSON))
        .andExpect(status().isCreated())
        .andExpect(header().string("Location", "/listings/10"))
        .andExpect(jsonPath("$.id").value(10))
        .andExpect(jsonPath("$.status").value("PENDING"));
  }

  @Test
  @WithMockUser(username = "7")
  void create_returns400_whenCapacityIsZero() throws Exception {
    mockMvc.perform(post("/listings").with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(VALID_JSON.replace("\"capacity\":3", "\"capacity\":0")))
        .andExpect(status().isBadRequest());
  }

  @Test
  @WithMockUser(username = "7")
  void create_returns400_whenTypeIsUnknown() throws Exception {
    mockMvc.perform(post("/listings").with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(VALID_JSON.replace("SHARED_ROOM", "CASTLE")))
        .andExpect(status().isBadRequest());
  }

  @Test
  @WithMockUser(username = "7")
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
  @WithMockUser(username = "7")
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
}