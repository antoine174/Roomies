package com.rommies.service;

import com.rommies.config.ScamAlertEvaluationProperties;
import com.rommies.entity.Report;
import com.rommies.entity.ScamAlert;
import com.rommies.enums.AlertSeverity;
import com.rommies.enums.ReportReasonCategory;
import com.rommies.enums.ReportStatus;
import com.rommies.enums.ScamAlertStatus;
import com.rommies.repository.ReportRepository;
import com.rommies.repository.ScamAlertRepository;
import com.rommies.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Set;

@Service
public class AlertEvaluationService {

    private static final Collection<ScamAlertStatus> ACTIVE_STATUSES =
            List.of(ScamAlertStatus.OPEN, ScamAlertStatus.UNDER_REVIEW);

    private static final String SCAM_SUSPECTED_TRIGGER = "SCAM_SUSPECTED";
    private static final String REPORT_VOLUME_TRIGGER = "REPORT_VOLUME_THRESHOLD";

    private final ReportRepository reportRepository;
    private final ScamAlertRepository scamAlertRepository;
    private final UserRepository userRepository;
    private final ScamAlertEvaluationProperties properties;

    public AlertEvaluationService(
            ReportRepository reportRepository,
            ScamAlertRepository scamAlertRepository,
            UserRepository userRepository,
            ScamAlertEvaluationProperties properties
    ) {
        this.reportRepository = reportRepository;
        this.scamAlertRepository = scamAlertRepository;
        this.userRepository = userRepository;
        this.properties = properties;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void evaluateReport(Report report) {
        userRepository.findByIdForUpdate(report.getTargetOwnerId())
                .orElseThrow(() -> new IllegalStateException(
                        "Report target owner not found: " + report.getTargetOwnerId()));

        ScamAlert activeAlert = scamAlertRepository.findFirstByTargetTypeAndTargetIdAndStatusIn(
                report.getTargetType(), report.getTargetId(), ACTIVE_STATUSES).orElse(null);

        if (activeAlert != null) {
            linkPendingReports(activeAlert, reportRepository.findByTargetTypeAndTargetIdAndStatus(
                    report.getTargetType(), report.getTargetId(), ReportStatus.PENDING));
            return;
        }

        Instant windowStart = Instant.now().minus(properties.getWindow());
        List<Report> windowReports = reportRepository.findByTargetTypeAndTargetIdAndStatusAndCreatedAtGreaterThanEqual(
                report.getTargetType(), report.getTargetId(), ReportStatus.PENDING, windowStart);
        long uniqueReporterCount = windowReports.stream()
                .map(Report::getReporterId)
                .distinct()
                .count();
        long scamReporterCount = reportRepository.countDistinctReportersForTargetAndReasonSince(
                report.getTargetType(),
                report.getTargetId(),
                ReportStatus.PENDING,
                windowStart,
                ReportReasonCategory.SCAM_SUSPECTED);

        boolean scamThresholdReached = scamReporterCount >= properties.getImmediateScamReporterThreshold();
        if (!scamThresholdReached && uniqueReporterCount < properties.getUniqueReporterThreshold()) {
            return;
        }

        ScamAlert alert = new ScamAlert();
        alert.setTargetType(report.getTargetType());
        alert.setTargetId(report.getTargetId());
        alert.setTargetOwnerId(report.getTargetOwnerId());
        alert.setStatus(ScamAlertStatus.OPEN);
        alert.setTriggerReason(scamThresholdReached ? SCAM_SUSPECTED_TRIGGER : REPORT_VOLUME_TRIGGER);
        linkPendingReports(alert, windowReports);
    }

    private void linkPendingReports(ScamAlert alert, List<Report> pendingReports) {
        Set<Report> linkedReports = alert.getReports();
        for (Report pendingReport : pendingReports) {
            pendingReport.setStatus(ReportStatus.LINKED_TO_ALERT);
            linkedReports.add(pendingReport);
        }

        if (linkedReports.isEmpty()) {
            return;
        }

        alert.setReportCount(linkedReports.size());
        AlertSeverity calculatedSeverity = calculateSeverity(linkedReports.size());
        if (alert.getSeverity() != null) {
            calculatedSeverity = higherSeverity(calculatedSeverity, alert.getSeverity());
        }
        boolean hasSuspectedScam = linkedReports.stream()
                .anyMatch(linked -> linked.getReasonCategory() == ReportReasonCategory.SCAM_SUSPECTED);
        if (hasSuspectedScam) {
            alert.setTriggerReason(SCAM_SUSPECTED_TRIGGER);
            calculatedSeverity = higherSeverity(calculatedSeverity, properties.getImmediateScamSeverity());
        }
        alert.setSeverity(calculatedSeverity);
        scamAlertRepository.save(alert);
    }

    private AlertSeverity calculateSeverity(int reportCount) {
        if (reportCount >= properties.getCriticalSeverityReportCount()) {
            return AlertSeverity.CRITICAL;
        }
        if (reportCount >= properties.getHighSeverityReportCount()) {
            return AlertSeverity.HIGH;
        }
        if (reportCount >= properties.getMediumSeverityReportCount()) {
            return AlertSeverity.MEDIUM;
        }
        return AlertSeverity.LOW;
    }

    private AlertSeverity higherSeverity(AlertSeverity first, AlertSeverity second) {
        return severityRank(first) >= severityRank(second) ? first : second;
    }

    private int severityRank(AlertSeverity severity) {
        return switch (severity) {
            case LOW -> 0;
            case MEDIUM -> 1;
            case HIGH -> 2;
            case CRITICAL -> 3;
        };
    }
}
