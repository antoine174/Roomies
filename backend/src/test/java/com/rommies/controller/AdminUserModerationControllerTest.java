package com.rommies.controller;

import com.rommies.config.SecurityConfig;
import com.rommies.dto.AccountBanResponseDto;
import com.rommies.dto.AuthenticationDto;
import com.rommies.entity.User;
import com.rommies.enums.AccountStatus;
import com.rommies.enums.Role;
import com.google.firebase.auth.FirebaseToken;
import com.rommies.middleware.FirebaseAuthFilter;
import com.rommies.middleware.FirebaseIdentityProvider;
import com.rommies.repository.UserRepository;
import com.rommies.service.AccountBanService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.mock;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdminUserModerationController.class)
@org.springframework.context.annotation.Import({SecurityConfig.class, FirebaseAuthFilter.class})
class AdminUserModerationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AccountBanService accountBanService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private FirebaseIdentityProvider firebaseIdentityProvider;

    @Test
    void adminCanBanUserAndReceivesBanResult() throws Exception {
        AuthenticationDto admin = new AuthenticationDto("admin@example.com", "admin-uid");
        var authentication = new UsernamePasswordAuthenticationToken(
                admin, null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
        when(accountBanService.banAccount(eq(81L), eq(admin), any()))
                .thenReturn(new AccountBanResponseDto(
                        81L, AccountStatus.BANNED_SCAMMER, Instant.parse("2026-12-18T10:00:00Z"), 3, 42L));

        mockMvc.perform(post("/api/admin/users/81/ban")
                        .with(authentication(authentication))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"designation":"SCAMMER","reason":"Confirmed scam","alertId":42}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(81))
                .andExpect(jsonPath("$.accountStatus").value("BANNED_SCAMMER"))
                .andExpect(jsonPath("$.hiddenListingsCount").value(3))
                .andExpect(jsonPath("$.alertId").value(42));

        verify(accountBanService).banAccount(eq(81L), eq(admin), any());
    }

    @Test
    void nonAdminCannotBanUser() throws Exception {
        AuthenticationDto seeker = new AuthenticationDto("seeker@example.com", "seeker-uid");
        var authentication = new UsernamePasswordAuthenticationToken(
                seeker, null, List.of(new SimpleGrantedAuthority("ROLE_SEEKER")));

        mockMvc.perform(post("/api/admin/users/81/ban")
                        .with(authentication(authentication))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"designation":"SPAM","reason":"Spam"}
                                """))
                .andExpect(status().isForbidden());

        verifyNoInteractions(accountBanService);
    }

    @Test
    void requiresDesignationAndReason() throws Exception {
        AuthenticationDto admin = new AuthenticationDto("admin@example.com", "admin-uid");
        var authentication = new UsernamePasswordAuthenticationToken(
                admin, null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

        mockMvc.perform(post("/api/admin/users/81/ban")
                        .with(authentication(authentication))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"alertId":42}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(accountBanService);
    }

    @Test
    void bannedAccountCannotUseAnAlreadyIssuedBearerToken() throws Exception {
        FirebaseToken token = mock(FirebaseToken.class);
        when(token.getUid()).thenReturn("banned-uid");
        when(token.getEmail()).thenReturn("banned@example.com");
        when(token.getClaims()).thenReturn(java.util.Map.of("token_version", 0));
        when(firebaseIdentityProvider.verifyIdToken("previously-issued-token", false)).thenReturn(token);
        User bannedUser = new User(
                91L, "banned-uid", "banned", "banned@example.com", Role.LISTER, null, null);
        bannedUser.setAccountStatus(AccountStatus.BANNED_SCAMMER);
        when(userRepository.findByFirebaseUid("banned-uid")).thenReturn(java.util.Optional.of(bannedUser));

        mockMvc.perform(post("/api/admin/users/81/ban")
                        .header("Authorization", "Bearer previously-issued-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"designation":"SCAMMER","reason":"Confirmed scam"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCOUNT_BANNED"));

        verifyNoInteractions(accountBanService);
    }
}
