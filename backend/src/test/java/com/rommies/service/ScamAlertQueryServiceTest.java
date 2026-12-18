package com.rommies.service;

import com.rommies.dto.ScamAlertSeverityCountDto;
import com.rommies.dto.ScamAlertStatusCountDto;
import com.rommies.dto.LinkedAlertReportDto;
import com.rommies.entity.ModerationAuditLog;
import com.rommies.enums.ReportReasonCategory;
import com.rommies.enums.ReportStatus;
import com.rommies.enums.Role;
import com.rommies.repository.ReportRepository;
import com.rommies.entity.ScamAlert;
import com.rommies.entity.User;
import com.rommies.enums.AlertSeverity;
import com.rommies.enums.AccountStatus;
import com.rommies.enums.ReportTargetType;
import com.rommies.enums.ScamAlertStatus;
import com.rommies.repository.CommentRepository;
import com.rommies.repository.ListingRepository;
import com.rommies.repository.ModerationAuditLogRepository;
import com.rommies.repository.ScamAlertRepository;
import com.rommies.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ScamAlertQueryServiceTest {

    private ScamAlertRepository scamAlertRepository;
    private UserRepository userRepository;
    private ReportRepository reportRepository;
    private ListingRepository listingRepository;
    private CommentRepository commentRepository;
    private ModerationAuditLogRepository moderationAuditLogRepository;
    private ScamAlertQueryService service;

    @BeforeEach
    void setUp() {
        scamAlertRepository = mock(ScamAlertRepository.class);
        userRepository = mock(UserRepository.class);
        reportRepository = mock(ReportRepository.class);
        listingRepository = mock(ListingRepository.class);
        commentRepository = mock(CommentRepository.class);
        moderationAuditLogRepository = mock(ModerationAuditLogRepository.class);
        service = new ScamAlertQueryService(
                scamAlertRepository,
                userRepository,
                listingRepository,
                commentRepository,
                reportRepository,
                moderationAuditLogRepository);
    }

    @Test
    void listUsesRequestedFiltersSeveritySortAndPagination() {
        when(scamAlertRepository.searchAlerts(
                eq(ScamAlertStatus.OPEN), eq(AlertSeverity.HIGH), eq(ReportTargetType.LISTING),
                eq("severity"), eq(false), any()))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 10), 0));

        service.getAlerts(
                ScamAlertStatus.OPEN, AlertSeverity.HIGH, ReportTargetType.LISTING,
                0, 10, "severity", Sort.Direction.DESC);

        verify(scamAlertRepository).searchAlerts(
                eq(ScamAlertStatus.OPEN), eq(AlertSeverity.HIGH), eq(ReportTargetType.LISTING),
                eq("severity"), eq(false), eq(PageRequest.of(0, 10)));
    }

    @Test
    void rejectsUnsupportedSortFields() {
        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () ->
                service.getAlerts(null, null, null, 0, 20, "reviewNote", Sort.Direction.DESC));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void listEnrichesBannedOwnerAndHiddenListingCountFromLatestAudit() {
        ScamAlert alert = new ScamAlert();
        alert.setId(10L);
        alert.setTargetType(ReportTargetType.ACCOUNT);
        alert.setTargetId(42L);
        alert.setTargetOwnerId(42L);
        alert.setSeverity(AlertSeverity.CRITICAL);
        alert.setTriggerReason("REPORT_VOLUME_THRESHOLD");
        alert.setReportCount(4);
        alert.setStatus(ScamAlertStatus.ACTION_TAKEN);
        User owner = new User();
        owner.setId(42L);
        owner.setAccountStatus(AccountStatus.BANNED_SPAM);
        when(scamAlertRepository.searchAlerts(null, null, null, "recency", false, PageRequest.of(0, 20)))
                .thenReturn(new PageImpl<>(List.of(alert), PageRequest.of(0, 20), 1));
        when(userRepository.findAllById(List.of(42L))).thenReturn(List.of(owner));
        when(moderationAuditLogRepository.findByAlertIdInOrderByCreatedAtDesc(List.of(10L)))
                .thenReturn(List.of(new ModerationAuditLog(
                        1L, "SEEKER_MARKED_SPAM", "ACCOUNT", 42L, 10L, "Confirmed spam",
                        Map.of("hiddenListingCount", 3))));

        var result = service.getAlerts(null, null, null, 0, 20, "recency", Sort.Direction.DESC);

        assertEquals(AccountStatus.BANNED_SPAM, result.getContent().get(0).targetOwnerAccountStatus());
        assertEquals("SEEKER_MARKED_SPAM", result.getContent().get(0).resolutionAction());
        assertEquals(3, result.getContent().get(0).hiddenListingsCount());
    }

    @Test
    void summaryIncludesZeroCountsForStatusesAndSeveritiesNotReturnedByDatabase() {
        when(scamAlertRepository.countAlertsByStatus())
                .thenReturn(List.of(new ScamAlertStatusCountDto(ScamAlertStatus.OPEN, 2L)));
        when(scamAlertRepository.countAlertsBySeverity())
                .thenReturn(List.of(new ScamAlertSeverityCountDto(AlertSeverity.HIGH, 1L)));

        var summary = service.getSummary();

        assertEquals(2L, summary.byStatus().get(ScamAlertStatus.OPEN));
        assertEquals(0L, summary.byStatus().get(ScamAlertStatus.REJECTED));
        assertEquals(1L, summary.bySeverity().get(AlertSeverity.HIGH));
        assertEquals(0L, summary.bySeverity().get(AlertSeverity.CRITICAL));
    }

    @Test
    void detailIncludesTargetSnapshotAndUniqueReporterCount() {
        Instant createdAt = Instant.parse("2026-12-18T00:00:00Z");
        ScamAlert alert = new ScamAlert();
        alert.setId(5L);
        alert.setTargetType(ReportTargetType.ACCOUNT);
        alert.setTargetId(42L);
        alert.setTargetOwnerId(42L);
        alert.setSeverity(AlertSeverity.HIGH);
        alert.setTriggerReason("SCAM_SUSPECTED");
        alert.setReportCount(3);
        alert.setStatus(ScamAlertStatus.OPEN);
        alert.setCreatedAt(createdAt);
        alert.setUpdatedAt(createdAt);
        User user = new User();
        user.setId(42L);
        user.setUsername("reported-user");
        user.setRole(Role.SEEKER);
        when(scamAlertRepository.findById(5L)).thenReturn(Optional.of(alert));
        when(userRepository.findById(42L)).thenReturn(Optional.of(user));
        when(scamAlertRepository.countDistinctReportersByAlertId(5L)).thenReturn(3L);
        when(scamAlertRepository.countByTargetOwnerIdAndIdNot(42L, 5L)).thenReturn(2L);
        when(reportRepository.findLinkedReportsByAlertId(5L)).thenReturn(List.of(
                new LinkedAlertReportDto(
                        20L, 17L, "reporter", ReportReasonCategory.SPAM,
                        "Promotional spam", ReportStatus.LINKED_TO_ALERT, createdAt)));
        when(moderationAuditLogRepository.findFirstByAlertIdOrderByCreatedAtDesc(5L))
                .thenReturn(Optional.of(new ModerationAuditLog(
                        1L, "SEEKER_MARKED_SPAM", "ACCOUNT", 42L, 5L, "Confirmed spam",
                        Map.of("hiddenListingCount", 4))));

        var detail = service.getAlert(5L);

        assertEquals("reported-user", detail.targetSnapshot().displayName());
        assertEquals("reported-user", detail.targetSnapshot().ownerDisplayName());
        assertEquals(2L, detail.priorAlertCount());
        assertEquals(3L, detail.reporterCount());
        assertEquals(Role.SEEKER, detail.targetOwnerRole());
        assertEquals(20L, detail.linkedReports().get(0).reportId());
        assertEquals("SEEKER_MARKED_SPAM", detail.resolutionAction());
        assertEquals(4, detail.hiddenListingsCount());
    }

    @Test
    void detailReturnsNotFoundForUnknownAlert() {
        when(scamAlertRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> service.getAlert(99L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void detailReturnsMissingTargetSnapshotWhenListingWasDeleted() {
        ScamAlert alert = new ScamAlert();
        alert.setId(6L);
        alert.setTargetType(ReportTargetType.LISTING);
        alert.setTargetId(88L);
        alert.setTargetOwnerId(42L);
        alert.setSeverity(AlertSeverity.HIGH);
        alert.setTriggerReason("SCAM_SUSPECTED");
        alert.setReportCount(1);
        alert.setStatus(ScamAlertStatus.OPEN);
        when(scamAlertRepository.findById(6L)).thenReturn(Optional.of(alert));
        when(userRepository.findById(42L)).thenReturn(Optional.empty());

        var detail = service.getAlert(6L);

        assertNull(detail.targetSnapshot().displayName());
        assertNull(detail.targetOwnerRole());
        assertEquals(List.of(), detail.linkedReports());
    }
}
