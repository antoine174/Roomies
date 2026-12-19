package com.rommies.controller;

import com.rommies.config.SecurityConfig;
import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.CommentResponseDto;
import com.rommies.dto.CreateCommentRequestDto;
import com.rommies.middleware.FirebaseIdentityProvider;
import com.rommies.repository.UserRepository;
import com.rommies.service.CommentService;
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

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CommentController.class)
@Import(SecurityConfig.class)
class CommentControllerTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean CommentService commentService;
    @MockitoBean UserRepository userRepository;
    @MockitoBean FirebaseIdentityProvider firebaseIdentityProvider;

    private final AuthenticationDto authDto = new AuthenticationDto("seeker@example.com", "seeker-uid");
    private final Authentication authToken = new UsernamePasswordAuthenticationToken(
            authDto, null, List.of(new SimpleGrantedAuthority("SEEKER")));

    @Test
    void getListingComments_isPublicAndIncludesRenterRating() throws Exception {
        CommentResponseDto dto = new CommentResponseDto(
                10L, 8L, 4L, "seeker", "Great room", Instant.parse("2026-12-18T10:00:00Z"), 5);
        when(commentService.getListingComments(8L)).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/listings/8/comments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].rating").value(5))
                .andExpect(jsonPath("$[0].content").value("Great room"));
    }

    @Test
    void addListingComment_requiresAuthentication() throws Exception {
        mockMvc.perform(post("/api/listings/8/comments")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"Nice place\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void addListingComment_returnsCreatedWhenAuthenticated() throws Exception {
        CommentResponseDto dto = new CommentResponseDto(
                10L, 8L, 4L, "seeker", "Nice place", Instant.parse("2026-12-18T10:00:00Z"), 4);
        when(commentService.addListingComment(eq(8L), eq(authDto), eq(new CreateCommentRequestDto("Nice place"))))
                .thenReturn(dto);

        mockMvc.perform(post("/api/listings/8/comments")
                        .with(csrf())
                        .with(authentication(authToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"Nice place\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.rating").value(4));
    }
}
