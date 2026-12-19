package com.rommies.controller;

import com.rommies.config.SecurityConfig;
import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.ListingRatingSummaryDto;
import com.rommies.dto.MyListingRatingDto;
import com.rommies.dto.RateListingRequestDto;
import com.rommies.dto.RateListingResponseDto;
import com.rommies.middleware.FirebaseIdentityProvider;
import com.rommies.repository.UserRepository;
import com.rommies.service.ListingRatingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ListingRatingController.class)
@Import(SecurityConfig.class)
class ListingRatingControllerTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean ListingRatingService listingRatingService;
    @MockitoBean UserRepository userRepository;
    @MockitoBean FirebaseIdentityProvider firebaseIdentityProvider;

    private final AuthenticationDto authDto = new AuthenticationDto("seeker@example.com", "seeker-uid");
    private final Authentication authToken = new UsernamePasswordAuthenticationToken(
            authDto, null, List.of(new SimpleGrantedAuthority("SEEKER")));

    @Test
    void getRatingSummary_isPublic() throws Exception {
        when(listingRatingService.getRatingSummary(8L))
                .thenReturn(new ListingRatingSummaryDto(8L, 4.5, 2L));

        mockMvc.perform(get("/api/listings/8/ratings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.listingId").value(8))
                .andExpect(jsonPath("$.averageRating").value(4.5))
                .andExpect(jsonPath("$.ratingCount").value(2));
    }

    @Test
    void getMyRating_requiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/listings/8/ratings/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getMyRating_returnsEligibilityWhenAuthenticated() throws Exception {
        when(listingRatingService.getMyRating(eq(8L), eq(authDto)))
                .thenReturn(new MyListingRatingDto(8L, true, 4));

        mockMvc.perform(get("/api/listings/8/ratings/me").with(authentication(authToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.canRate").value(true))
                .andExpect(jsonPath("$.userRating").value(4));
    }

    @Test
    void rateListing_returnsUpdatedSummary() throws Exception {
        when(listingRatingService.rateListing(eq(8L), eq(authDto), eq(new RateListingRequestDto(5))))
                .thenReturn(new RateListingResponseDto(8L, 5, 4.7, 3L));

        mockMvc.perform(put("/api/listings/8/ratings")
                        .with(csrf())
                        .with(authentication(authToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"score\":5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userRating").value(5))
                .andExpect(jsonPath("$.averageRating").value(4.7))
                .andExpect(jsonPath("$.ratingCount").value(3));
    }

    @Test
    void rateListing_rejectsOutOfRangeScore() throws Exception {
        mockMvc.perform(put("/api/listings/8/ratings")
                        .with(csrf())
                        .with(authentication(authToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"score\":6}"))
                .andExpect(status().isBadRequest());
    }
}
