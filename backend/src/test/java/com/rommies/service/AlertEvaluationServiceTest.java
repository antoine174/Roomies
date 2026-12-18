package com.rommies.service;

import com.rommies.config.ScamAlertEvaluationProperties;
import com.rommies.entity.Report;
import com.rommies.entity.ScamAlert;
import com.rommies.entity.User;
import com.rommies.enums.AlertSeverity;
import com.rommies.enums.ReportReasonCategory;
import com.rommies.enums.ReportStatus;
import com.rommies.enums.ReportTargetType;
import com.rommies.enums.ScamAlertStatus;
import com.rommies.repository.ReportRepository;
import com.rommies.repository.ScamAlertRepository;
import com.rommies.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AlertEvaluationServiceTest {

    private ReportRepository reportRepository;
    private ScamAlertRepository scamAlertRepository;
    private UserRepository userRepository;
    private ScamAlertEvaluationProperties properties;
    private AlertEvaluationService service;

    @BeforeEach
    void setUp() {
        reportRepository = mock(ReportRepository.class);
        scamAlertRepository = mock(ScamAlertRepository.class);
        userRepository = mock(UserRepository.class);
        properties = new ScamAlertEvaluationProperties();
        service = new AlertEvaluationService(reportRepository, scamAlertRepository, userRepository, properties);

        when(userRepository.findByIdForUpdate(99L)).thenReturn(Optional.of(new User()));
        when(scamAlertRepository.findFirstByTargetTypeAndTargetIdAndStatusIn(
                eq(ReportTargetType.LISTING), eq(8L), any())).thenReturn(Optional.empty());
        when(reportRepository.countDistinctReportersForTargetAndReasonSince(
                eq(ReportTargetType.LISTING), eq(8L), eq(ReportStatus.PENDING), any(),
                eq(ReportReasonCategory.SCAM_SUSPECTED))).thenReturn(0L);
    }

    @Test
    void createsHighAlertImmediatelyForSuspectedScamAndLinksReport() {
        Report report = report(1L, 1L, ReportReasonCategory.SCAM_SUSPECTED);
        when(reportRepository.findByTargetTypeAndTargetIdAndStatusAndCreatedAtGreaterThanEqual(
                eq(ReportTargetType.LISTING), eq(8L), eq(ReportStatus.PENDING), any()))
                .thenReturn(List.of(report));
        when(reportRepository.countDistinctReportersForTargetAndReasonSince(
                eq(ReportTargetType.LISTING), eq(8L), eq(ReportStatus.PENDING), any(),
                eq(ReportReasonCategory.SCAM_SUSPECTED))).thenReturn(1L);

        service.evaluateReport(report);

        verify(scamAlertRepository).save(org.mockito.ArgumentMatchers.argThat(alert ->
                alert.getStatus() == ScamAlertStatus.OPEN
                        && alert.getSeverity() == AlertSeverity.HIGH
                        && alert.getReportCount() == 1
                        && alert.getTriggerReason().equals("SCAM_SUSPECTED")
                        && alert.getReports().contains(report)));
        assertEquals(ReportStatus.LINKED_TO_ALERT, report.getStatus());
    }

    @Test
    void createsAlertAtUniqueReporterThresholdAndLinksAllContributingReports() {
        List<Report> reports = new ArrayList<>();
        for (long reporterId = 1; reporterId <= 5; reporterId++) {
            reports.add(report(reporterId, reporterId, ReportReasonCategory.SPAM));
        }
        when(reportRepository.findByTargetTypeAndTargetIdAndStatusAndCreatedAtGreaterThanEqual(
                eq(ReportTargetType.LISTING), eq(8L), eq(ReportStatus.PENDING), any()))
                .thenReturn(reports);

        service.evaluateReport(reports.get(reports.size() - 1));

        verify(scamAlertRepository).save(org.mockito.ArgumentMatchers.argThat(alert ->
                alert.getSeverity() == AlertSeverity.HIGH
                        && alert.getReportCount() == 5
                        && alert.getTriggerReason().equals("REPORT_VOLUME_THRESHOLD")
                        && alert.getReports().size() == 5));
        assertEquals(5, reports.stream().filter(report -> report.getStatus() == ReportStatus.LINKED_TO_ALERT).count());
    }

    @Test
    void leavesReportsPendingBelowThreshold() {
        Report report = report(1L, 1L, ReportReasonCategory.SPAM);
        when(reportRepository.findByTargetTypeAndTargetIdAndStatusAndCreatedAtGreaterThanEqual(
                eq(ReportTargetType.LISTING), eq(8L), eq(ReportStatus.PENDING), any()))
                .thenReturn(List.of(report));

        service.evaluateReport(report);

        verify(scamAlertRepository, never()).save(any(ScamAlert.class));
        assertEquals(ReportStatus.PENDING, report.getStatus());
    }

    @Test
    void duplicateReportsFromOneReporterDoNotSatisfyUniqueReporterThreshold() {
        Report firstReport = report(1L, 1L, ReportReasonCategory.SPAM);
        Report repeatedReport = report(2L, 1L, ReportReasonCategory.SPAM);
        when(reportRepository.findByTargetTypeAndTargetIdAndStatusAndCreatedAtGreaterThanEqual(
                eq(ReportTargetType.LISTING), eq(8L), eq(ReportStatus.PENDING), any()))
                .thenReturn(List.of(firstReport, repeatedReport));

        service.evaluateReport(repeatedReport);

        verify(scamAlertRepository, never()).save(any(ScamAlert.class));
        assertEquals(ReportStatus.PENDING, firstReport.getStatus());
        assertEquals(ReportStatus.PENDING, repeatedReport.getStatus());
    }

    @Test
    void appendsPendingReportsToExistingActiveAlertAndRecalculatesSeverity() {
        Report report = report(1L, 1L, ReportReasonCategory.SPAM);
        ScamAlert alert = new ScamAlert();
        alert.setReports(new LinkedHashSet<>());
        when(scamAlertRepository.findFirstByTargetTypeAndTargetIdAndStatusIn(
                eq(ReportTargetType.LISTING), eq(8L), any())).thenReturn(Optional.of(alert));
        when(reportRepository.findByTargetTypeAndTargetIdAndStatus(
                ReportTargetType.LISTING, 8L, ReportStatus.PENDING)).thenReturn(List.of(report));

        service.evaluateReport(report);

        verify(scamAlertRepository).save(alert);
        assertEquals(1, alert.getReportCount());
        assertEquals(AlertSeverity.LOW, alert.getSeverity());
        assertEquals(ReportStatus.LINKED_TO_ALERT, report.getStatus());
    }

    @Test
    void doesNotDowngradeSeverityOfExistingAlert() {
        Report report = report(1L, 1L, ReportReasonCategory.SPAM);
        ScamAlert alert = new ScamAlert();
        alert.setSeverity(AlertSeverity.HIGH);
        alert.setReports(new LinkedHashSet<>());
        when(scamAlertRepository.findFirstByTargetTypeAndTargetIdAndStatusIn(
                eq(ReportTargetType.LISTING), eq(8L), any())).thenReturn(Optional.of(alert));
        when(reportRepository.findByTargetTypeAndTargetIdAndStatus(
                ReportTargetType.LISTING, 8L, ReportStatus.PENDING)).thenReturn(List.of(report));

        service.evaluateReport(report);

        assertEquals(AlertSeverity.HIGH, alert.getSeverity());
    }

    @Test
    void escalatesExistingAlertFromMediumToHighAndCritical() {
        ScamAlert alert = new ScamAlert();
        alert.setSeverity(AlertSeverity.MEDIUM);
        alert.setReports(new LinkedHashSet<>());
        for (long reportId = 1; reportId <= 3; reportId++) {
            Report linkedReport = report(reportId, reportId, ReportReasonCategory.SPAM);
            linkedReport.setStatus(ReportStatus.LINKED_TO_ALERT);
            alert.getReports().add(linkedReport);
        }

        List<Report> highSeverityReports = new ArrayList<>();
        for (long reportId = 4; reportId <= 5; reportId++) {
            highSeverityReports.add(report(reportId, reportId, ReportReasonCategory.SPAM));
        }
        List<Report> criticalSeverityReports = new ArrayList<>();
        for (long reportId = 6; reportId <= 10; reportId++) {
            criticalSeverityReports.add(report(reportId, reportId, ReportReasonCategory.SPAM));
        }

        when(scamAlertRepository.findFirstByTargetTypeAndTargetIdAndStatusIn(
                eq(ReportTargetType.LISTING), eq(8L), any())).thenReturn(Optional.of(alert));
        when(reportRepository.findByTargetTypeAndTargetIdAndStatus(
                ReportTargetType.LISTING, 8L, ReportStatus.PENDING))
                .thenReturn(highSeverityReports)
                .thenReturn(criticalSeverityReports);

        service.evaluateReport(highSeverityReports.get(0));
        assertEquals(AlertSeverity.HIGH, alert.getSeverity());
        assertEquals(5, alert.getReportCount());

        service.evaluateReport(criticalSeverityReports.get(0));
        assertEquals(AlertSeverity.CRITICAL, alert.getSeverity());
        assertEquals(10, alert.getReportCount());
    }

    private Report report(Long id, Long reporterId, ReportReasonCategory reason) {
        Report report = new Report();
        report.setId(id);
        report.setReporterId(reporterId);
        report.setTargetType(ReportTargetType.LISTING);
        report.setTargetId(8L);
        report.setTargetOwnerId(99L);
        report.setReasonCategory(reason);
        report.setStatus(ReportStatus.PENDING);
        report.setCreatedAt(Instant.now());
        return report;
    }
}
