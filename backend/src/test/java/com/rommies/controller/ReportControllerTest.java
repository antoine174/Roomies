package com.rommies.controller;

import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.ReportSubmissionResponseDto;
import com.rommies.middleware.FirebaseIdentityProvider;
import com.rommies.repository.UserRepository;
import com.rommies.service.ReportService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReportController.class)
class ReportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReportService reportService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private FirebaseIdentityProvider firebaseIdentityProvider;

    private final AuthenticationDto authDto = new AuthenticationDto("reporter@example.com", "reporter-uid");
    private final Authentication authToken =
            new UsernamePasswordAuthenticationToken(authDto, null, List.of());

    @Test
    void submitReportReturnsCreatedReportIdAndTimestamp() throws Exception {
        Instant createdAt = Instant.parse("2026-12-17T20:00:00Z");
        when(reportService.submitReport(eq(authDto), org.mockito.ArgumentMatchers.any()))
                .thenReturn(new ReportSubmissionResponseDto(12L, createdAt));

        mockMvc.perform(post("/api/reports")
                        .with(csrf())
                        .with(authentication(authToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "targetType": "LISTING",
                                  "targetId": 8,
                                  "reasonCategory": "SPAM",
                                  "details": "Repeated spam"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reportId").value(12))
                .andExpect(jsonPath("$.createdAt").value("2026-12-17T20:00:00Z"));

        verify(reportService).submitReport(eq(authDto), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void submitReportRejectsInvalidRequestBeforeCallingService() throws Exception {
        mockMvc.perform(post("/api/reports")
                        .with(csrf())
                        .with(authentication(authToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "targetType": "LISTING",
                                  "targetId": 0,
                                  "reasonCategory": "SPAM"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void submitReportRequiresAuthentication() throws Exception {
        mockMvc.perform(post("/api/reports")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "targetType": "LISTING",
                                  "targetId": 8,
                                  "reasonCategory": "SPAM"
                                }
                                """))
                .andExpect(status().is4xxClientError());

        verifyNoInteractions(reportService);
    }
}
