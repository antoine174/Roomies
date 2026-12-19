package com.rommies.controller;

import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.ListingCardDto;
import com.rommies.dto.ListingDetailsDto;
import com.rommies.enums.GenderRestriction;
import com.rommies.enums.ListingType;
import com.rommies.middleware.FirebaseIdentityProvider;
import com.rommies.repository.UserRepository;
import com.rommies.service.FavoriteService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(FavoriteController.class)
class FavoriteControllerTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean FavoriteService favoriteService;
    @MockitoBean UserRepository userRepository;
    @MockitoBean FirebaseIdentityProvider firebaseIdentityProvider;

    private final AuthenticationDto authDto = new AuthenticationDto("seeker@example.com", "uid_seeker");
    private final Authentication authToken =
            new UsernamePasswordAuthenticationToken(authDto, null, List.of());

    @Test
    void getFavorites_returnsPagedCards() throws Exception {
        ListingCardDto card = new ListingCardDto(
                1L, "Shared room", BigDecimal.valueOf(2500), 2, 2, 2, true,
                LocalDate.of(2026, 12, 1), ListingType.SHARED_ROOM, GenderRestriction.ANY,
                "Alexandria", "Camp Caesar", "https://res.cloudinary.com/demo/image/upload/a.jpg", 2L, null, 0L);
        when(favoriteService.getFavoriteListings(eq(authDto), eq(0), eq(12)))
                .thenReturn(new PageImpl<>(List.of(card), PageRequest.of(0, 12), 1));

        mockMvc.perform(get("/users/favorites").with(authentication(authToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.content[0].listerId").value(2))
                .andExpect(jsonPath("$.content[0].title").value("Shared room"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void getFavoriteIds_returnsIdList() throws Exception {
        when(favoriteService.getFavoriteListingIds(eq(authDto))).thenReturn(List.of(3L, 1L));

        mockMvc.perform(get("/users/favorites/ids").with(authentication(authToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0]").value(3))
                .andExpect(jsonPath("$[1]").value(1));
    }

    @Test
    void getFavoriteDetails_returnsListingDetails() throws Exception {
        ListingDetailsDto details = new ListingDetailsDto(
                1L, "Shared room", BigDecimal.valueOf(2500), 2, 2, 2, true,
                LocalDate.of(2026, 12, 1), ListingType.SHARED_ROOM, GenderRestriction.ANY,
                "No smoking", "Camp Caesar", BigDecimal.valueOf(29.9187), BigDecimal.valueOf(31.2001),
                "Alexandria", "Camp Caesar", List.of("https://res.cloudinary.com/demo/image/upload/a.jpg"), 2L, null, 0L);
        when(favoriteService.getFavoriteListingDetails(eq(authDto), eq(1L))).thenReturn(details);

        mockMvc.perform(get("/users/favorites/1").with(authentication(authToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.rentalTerms").value("No smoking"))
                .andExpect(jsonPath("$.imageUrls[0]").value("https://res.cloudinary.com/demo/image/upload/a.jpg"));
    }

    @Test
    void saveFavorite_returnsNoContent() throws Exception {
        mockMvc.perform(post("/users/favorites/1").with(csrf()).with(authentication(authToken)))
                .andExpect(status().isNoContent());

        verify(favoriteService).saveFavorite(eq(authDto), eq(1L));
    }

    @Test
    void deleteFavorite_returnsNoContent() throws Exception {
        mockMvc.perform(delete("/users/favorites/1").with(csrf()).with(authentication(authToken)))
                .andExpect(status().isNoContent());

        verify(favoriteService).deleteFavorite(eq(authDto), eq(1L));
    }

    @Test
    void getFavorites_returnsUnauthorized_whenUnauthenticated() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated"))
                .when(favoriteService).getFavoriteListings(isNull(), eq(0), eq(12));

        mockMvc.perform(get("/users/favorites").with(authentication(
                new UsernamePasswordAuthenticationToken(null, null, List.of()))))
                .andExpect(status().isUnauthorized());
    }
}
