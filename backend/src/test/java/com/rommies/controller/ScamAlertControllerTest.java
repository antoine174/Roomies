package com.rommies.controller;

import com.rommies.dto.AlertTargetSnapshotDto;
import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.AlertRejectionResponseDto;
import com.rommies.dto.ScamAlertDetailDto;
import com.rommies.dto.ScamAlertListItemDto;
import com.rommies.dto.ScamAlertSummaryDto;
import com.rommies.service.AlertModerationService;
import com.rommies.dto.RejectScamAlertRequestDto;
import com.rommies.enums.AlertRejectionReason;
import com.rommies.enums.AlertSeverity;
import com.rommies.enums.Role;
import com.rommies.enums.ReportTargetType;
import com.rommies.enums.ScamAlertStatus;
import com.rommies.config.SecurityConfig;
import com.rommies.middleware.FirebaseAuthFilter;
import com.rommies.middleware.FirebaseIdentityProvider;
import com.rommies.repository.UserRepository;
import com.rommies.service.ScamAlertQueryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.any;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ScamAlertController.class)
@Import({SecurityConfig.class, FirebaseAuthFilter.class})
class ScamAlertControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ScamAlertQueryService scamAlertQueryService;

    @MockitoBean
    private AlertModerationService alertModerationService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private FirebaseIdentityProvider firebaseIdentityProvider;

    @Test
    @WithMockUser(roles = "ADMIN")
    void listsFilteredAlertsWithRequestedSort() throws Exception {
        ScamAlertListItemDto alert = new ScamAlertListItemDto(
                7L, ReportTargetType.LISTING, 8L, 9L, AlertSeverity.CRITICAL,
                "SCAM_SUSPECTED", 3, ScamAlertStatus.OPEN,
                Instant.parse("2026-12-18T00:00:00Z"), Instant.parse("2026-12-18T00:00:00Z"),
                null, null, null);
        when(scamAlertQueryService.getAlerts(
                ScamAlertStatus.OPEN, AlertSeverity.CRITICAL, ReportTargetType.LISTING,
                1, 25, "severity", Sort.Direction.DESC))
                .thenReturn(new PageImpl<>(List.of(alert), PageRequest.of(1, 25), 1));

        mockMvc.perform(get("/api/admin/alerts")
                        .param("status", "OPEN")
                        .param("severity", "CRITICAL")
                        .param("targetType", "LISTING")
                        .param("page", "1")
                        .param("size", "25")
                        .param("sortBy", "severity")
                        .param("sortDirection", "DESC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(7))
                .andExpect(jsonPath("$.content[0].severity").value("CRITICAL"));

        verify(scamAlertQueryService).getAlerts(
                ScamAlertStatus.OPEN, AlertSeverity.CRITICAL, ReportTargetType.LISTING,
                1, 25, "severity", Sort.Direction.DESC);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void returnsSummaryCounts() throws Exception {
        when(scamAlertQueryService.getSummary()).thenReturn(new ScamAlertSummaryDto(
                Map.of(ScamAlertStatus.OPEN, 2L),
                Map.of(AlertSeverity.HIGH, 1L)));

        mockMvc.perform(get("/api/admin/alerts/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.byStatus.OPEN").value(2))
                .andExpect(jsonPath("$.bySeverity.HIGH").value(1));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void returnsAlertMetadataAndTargetSnapshot() throws Exception {
        ScamAlertDetailDto detail = new ScamAlertDetailDto(
                7L, ReportTargetType.LISTING, 8L, 9L, AlertSeverity.HIGH,
                "REPORT_VOLUME_THRESHOLD", 5, ScamAlertStatus.OPEN, null, null,
                null, Instant.parse("2026-12-18T00:00:00Z"), Instant.parse("2026-12-18T00:00:00Z"),
                new AlertTargetSnapshotDto(ReportTargetType.LISTING, 8L, "Room near campus",
                        "No pets", 9L, "Lister", Role.LISTER,
                        null, null, null, null, null, null),
                Role.LISTER, 1, 5, List.of(), null, null);
        when(scamAlertQueryService.getAlert(7L)).thenReturn(detail);

        mockMvc.perform(get("/api/admin/alerts/7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.targetSnapshot.displayName").value("Room near campus"))
                .andExpect(jsonPath("$.reporterCount").value(5));
    }

    @Test
    void rejectsAlertWithReasonAndAuthenticatedAdmin() throws Exception {
        AuthenticationDto principal = new AuthenticationDto("admin@example.com", "admin-uid");
        var authToken = new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                principal, null, List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_ADMIN")));
        when(alertModerationService.rejectAlert(eq(7L), eq(principal), any()))
                .thenReturn(new AlertRejectionResponseDto(7L, ScamAlertStatus.REJECTED,
                        Instant.parse("2026-12-18T00:00:00Z")));

        mockMvc.perform(post("/api/admin/alerts/7/reject")
                        .with(authentication(authToken))
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("""
                                {"reason":"FALSE_POSITIVE","comment":"No violation found"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));

        verify(alertModerationService).rejectAlert(eq(7L), eq(principal), any());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void rejectsInvalidRejectionRequest() throws Exception {
        mockMvc.perform(post("/api/admin/alerts/7/reject")
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("""
                                {"comment":"Missing reason"}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(alertModerationService);
    }

    @Test
    @WithMockUser(roles = "SEEKER")
    void rejectsNonAdminUsers() throws Exception {
        mockMvc.perform(get("/api/admin/alerts/summary"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(scamAlertQueryService);
    }
}
