package com.rommies.service;

import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.RejectScamAlertRequestDto;
import com.rommies.entity.ModerationAuditLog;
import com.rommies.entity.ScamAlert;
import com.rommies.entity.User;
import com.rommies.enums.AlertRejectionReason;
import com.rommies.enums.AlertSeverity;
import com.rommies.enums.ReportTargetType;
import com.rommies.enums.Role;
import com.rommies.enums.ScamAlertStatus;
import com.rommies.repository.ModerationAuditLogRepository;
import com.rommies.repository.ReportRepository;
import com.rommies.repository.ScamAlertRepository;
import com.rommies.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AlertModerationServiceTest {

    private ScamAlertRepository scamAlertRepository;
    private ReportRepository reportRepository;
    private UserRepository userRepository;
    private ModerationAuditLogRepository moderationAuditLogRepository;
    private AlertModerationService service;
    private ScamAlert alert;
    private User admin;
    private final AuthenticationDto principal = new AuthenticationDto("admin@example.com", "admin-uid");

    @BeforeEach
    void setUp() {
        scamAlertRepository = mock(ScamAlertRepository.class);
        reportRepository = mock(ReportRepository.class);
        userRepository = mock(UserRepository.class);
        moderationAuditLogRepository = mock(ModerationAuditLogRepository.class);
        service = new AlertModerationService(
                scamAlertRepository, reportRepository, userRepository, moderationAuditLogRepository);

        alert = new ScamAlert();
        alert.setId(7L);
        alert.setTargetType(ReportTargetType.LISTING);
        alert.setTargetId(8L);
        alert.setTargetOwnerId(9L);
        alert.setSeverity(AlertSeverity.HIGH);
        alert.setStatus(ScamAlertStatus.UNDER_REVIEW);
        admin = new User();
        admin.setId(2L);
        admin.setRole(Role.ADMIN);

        when(userRepository.findByFirebaseUid("admin-uid")).thenReturn(Optional.of(admin));
        when(scamAlertRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(alert));
    }

    @Test
    void rejectionUpdatesAlertReportsAndAuditLogAtomically() {
        var response = service.rejectAlert(
                7L, principal,
                new RejectScamAlertRequestDto(AlertRejectionReason.FALSE_POSITIVE, " No violation found "));

        assertAll(
                () -> assertEquals(7L, response.alertId()),
                () -> assertEquals(ScamAlertStatus.REJECTED, response.status()),
                () -> assertEquals(ScamAlertStatus.REJECTED, alert.getStatus()),
                () -> assertEquals(2L, alert.getReviewedBy()),
                () -> assertEquals("FALSE_POSITIVE: No violation found", alert.getReviewNote()),
                () -> assertEquals(response.resolvedAt(), alert.getResolvedAt())
        );
        verify(scamAlertRepository).save(alert);
        verify(reportRepository).dismissLinkedReports(7L);
        verify(moderationAuditLogRepository).save(argThat(audit ->
                audit.getAdminId().equals(2L)
                        && audit.getActionType().equals("ALERT_REJECTED")
                        && audit.getTargetEntityType().equals("LISTING")
                        && audit.getTargetEntityId().equals(8L)
                        && audit.getAlertId().equals(7L)
                        && audit.getReason().equals("FALSE_POSITIVE")
                        && audit.getMetadataJson().get("comment").equals("No violation found")));
    }

    @Test
    void rejectsAlreadyResolvedAlertsWithoutWritingAuditOrUpdatingReports() {
        alert.setStatus(ScamAlertStatus.REJECTED);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () ->
                service.rejectAlert(
                        7L, principal,
                        new RejectScamAlertRequestDto(AlertRejectionReason.NO_VIOLATION, null)));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(scamAlertRepository, never()).save(alert);
        verify(reportRepository, never()).dismissLinkedReports(7L);
        verify(moderationAuditLogRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void returnsNotFoundForMissingAlert() {
        when(scamAlertRepository.findByIdForUpdate(99L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () ->
                service.rejectAlert(
                        99L, principal,
                        new RejectScamAlertRequestDto(AlertRejectionReason.INSUFFICIENT_EVIDENCE, null)));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }
}
