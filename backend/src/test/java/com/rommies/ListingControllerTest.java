package com.rommies;

import com.rommies.dto.ListingResponse;
import com.rommies.enums.ListingStatus;
import com.rommies.enums.ListingType;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ListingController.class)
class ListingControllerTest {

  @Autowired MockMvc mockMvc;
  @MockitoBean ListingService listingService;   // @MockitoBean on Spring Boot 3.4+
  @MockitoBean UserRepository userRepository;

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
}