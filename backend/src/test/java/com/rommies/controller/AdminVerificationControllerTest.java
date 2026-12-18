package com.rommies.controller;

import com.rommies.config.SecurityConfig;
import com.rommies.dto.AdminVerificationDetailDto;
import com.rommies.dto.AdminVerificationDetailDto.GesturePreviewDto;
import com.rommies.dto.AdminVerificationSummaryDto;
import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.VerificationStatusDto.VerificationState;
import com.rommies.enums.VerificationGestureType;
import com.rommies.exception.GlobalExceptionHandler;
import com.rommies.middleware.FirebaseAuthFilter;
import com.rommies.middleware.FirebaseIdentityProvider;
import com.rommies.repository.UserRepository;
import com.rommies.service.AdminVerificationService;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdminVerificationController.class)
@Import({SecurityConfig.class, FirebaseAuthFilter.class, GlobalExceptionHandler.class})
class AdminVerificationControllerTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean AdminVerificationService adminVerificationService;
    @MockitoBean UserRepository userRepository;
    @MockitoBean FirebaseIdentityProvider firebaseIdentityProvider;

    private static Authentication authFor(String uid, String email, String authority) {
        return new UsernamePasswordAuthenticationToken(
                new AuthenticationDto(email, uid),
                null,
                List.of(new SimpleGrantedAuthority(authority)));
    }

    @Test
    void getPendingVerifications_returns200_whenAdmin() throws Exception {
        AdminVerificationSummaryDto item = new AdminVerificationSummaryDto(
                10L,
                "host_alice",
                "alice@rommies.com",
                true,
                List.of(VerificationGestureType.PEACE_SIGN, VerificationGestureType.THUMBS_UP),
                List.of(VerificationGestureType.values()),
                Instant.parse("2026-01-01T10:05:00Z"),
                VerificationState.PENDING_REVIEW
        );
        when(adminVerificationService.getPendingVerifications(any())).thenReturn(List.of(item));

        mockMvc.perform(get("/admin/verifications/pending")
                        .with(authentication(authFor("uid-admin", "admin@rommies.com", "ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].userId").value(10))
                .andExpect(jsonPath("$[0].username").value("host_alice"))
                .andExpect(jsonPath("$[0].verificationStatus").value("PENDING_REVIEW"))
                .andExpect(jsonPath("$[0].govIdImage").doesNotExist())
                .andExpect(jsonPath("$[0].publicId").doesNotExist());
    }

    @Test
    void getVerificationDetail_returns200_whenAdmin() throws Exception {
        AdminVerificationDetailDto detail = new AdminVerificationDetailDto(
                10L,
                "host_alice",
                "alice@rommies.com",
                false,
                VerificationState.PENDING_REVIEW,
                "https://res.cloudinary.com/demo/image/authenticated/s--gov--/verification/10/id",
                List.of(
                        new GesturePreviewDto(
                                VerificationGestureType.PEACE_SIGN,
                                "https://res.cloudinary.com/demo/image/authenticated/s--p--/verification/10/peace",
                                Instant.parse("2026-01-01T10:00:00Z")
                        )
                )
        );
        when(adminVerificationService.getVerificationDetail(any(), eq(10L))).thenReturn(detail);

        mockMvc.perform(get("/admin/verifications/10")
                        .with(authentication(authFor("uid-admin", "admin@rommies.com", "ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(10))
                .andExpect(jsonPath("$.isVerified").value(false))
                .andExpect(jsonPath("$.govIdUrl").value(detail.govIdUrl()))
                .andExpect(jsonPath("$.gestures[0].gestureType").value("PEACE_SIGN"));
    }

    @Test
    void approveLister_returns200_whenAdmin() throws Exception {
        AdminVerificationDetailDto detail = new AdminVerificationDetailDto(
                10L, "host_alice", "alice@rommies.com", true, VerificationState.VERIFIED, null, List.of());
        when(adminVerificationService.approveLister(any(), eq(10L))).thenReturn(detail);

        mockMvc.perform(post("/admin/verifications/10/approve")
                        .with(authentication(authFor("uid-admin", "admin@rommies.com", "ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isVerified").value(true))
                .andExpect(jsonPath("$.verificationStatus").value("VERIFIED"));

        verify(adminVerificationService).approveLister(any(), eq(10L));
    }

    @Test
    void rejectLister_acceptsOptionalReasonBody_whenAdmin() throws Exception {
        AdminVerificationDetailDto detail = new AdminVerificationDetailDto(
                10L, "host_alice", "alice@rommies.com", false, VerificationState.UNSUBMITTED, null, List.of());
        when(adminVerificationService.rejectLister(any(), eq(10L), eq("Blurry photo"))).thenReturn(detail);
        when(adminVerificationService.rejectLister(any(), eq(10L), isNull())).thenReturn(detail);

        mockMvc.perform(post("/admin/verifications/10/reject")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Blurry photo\"}")
                        .with(authentication(authFor("uid-admin", "admin@rommies.com", "ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isVerified").value(false))
                .andExpect(jsonPath("$.verificationStatus").value("UNSUBMITTED"));

        mockMvc.perform(post("/admin/verifications/10/reject")
                        .with(authentication(authFor("uid-admin", "admin@rommies.com", "ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verificationStatus").value("UNSUBMITTED"));
    }

    @Test
    void endpoints_return403_whenListerOrSeeker() throws Exception {
        for (String role : List.of("LISTER", "SEEKER")) {
            Authentication auth = authFor("uid-" + role, role + "@rommies.com", role);
            mockMvc.perform(get("/admin/verifications/pending").with(authentication(auth)))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/admin/verifications/10").with(authentication(auth)))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/admin/verifications/10/approve").with(authentication(auth)))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/admin/verifications/10/reject").with(authentication(auth)))
                    .andExpect(status().isForbidden());
        }

        verifyNoInteractions(adminVerificationService);
    }

    @Test
    void endpoints_return401_whenUnauthenticated() throws Exception {
        mockMvc.perform(get("/admin/verifications/pending"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/admin/verifications/10"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/admin/verifications/10/approve"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/admin/verifications/10/reject"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(adminVerificationService);
    }
}
