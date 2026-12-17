package com.rommies.service;

import com.rommies.dto.ScamAlertSeverityCountDto;
import com.rommies.dto.ScamAlertStatusCountDto;
import com.rommies.entity.ScamAlert;
import com.rommies.entity.User;
import com.rommies.enums.AlertSeverity;
import com.rommies.enums.ReportTargetType;
import com.rommies.enums.ScamAlertStatus;
import com.rommies.repository.CommentRepository;
import com.rommies.repository.ListingRepository;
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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ScamAlertQueryServiceTest {

    private ScamAlertRepository scamAlertRepository;
    private UserRepository userRepository;
    private ScamAlertQueryService service;

    @BeforeEach
    void setUp() {
        scamAlertRepository = mock(ScamAlertRepository.class);
        userRepository = mock(UserRepository.class);
        service = new ScamAlertQueryService(
                scamAlertRepository,
                userRepository,
                mock(ListingRepository.class),
                mock(CommentRepository.class));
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
        when(scamAlertRepository.findById(5L)).thenReturn(Optional.of(alert));
        when(userRepository.findById(42L)).thenReturn(Optional.of(user));
        when(scamAlertRepository.countDistinctReportersByAlertId(5L)).thenReturn(3L);

        var detail = service.getAlert(5L);

        assertEquals("reported-user", detail.targetSnapshot().displayName());
        assertEquals("reported-user", detail.targetSnapshot().ownerDisplayName());
        assertEquals(3L, detail.reporterCount());
    }

    @Test
    void detailReturnsNotFoundForUnknownAlert() {
        when(scamAlertRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> service.getAlert(99L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }
}
