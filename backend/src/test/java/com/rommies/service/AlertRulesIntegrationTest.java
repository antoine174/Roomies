package com.rommies.service;

import com.rommies.entity.Report;
import com.rommies.entity.ScamAlert;
import com.rommies.entity.User;
import com.rommies.enums.AlertSeverity;
import com.rommies.enums.ReportReasonCategory;
import com.rommies.enums.ReportStatus;
import com.rommies.enums.ReportTargetType;
import com.rommies.enums.Role;
import com.rommies.enums.ScamAlertStatus;
import com.rommies.repository.ReportRepository;
import com.rommies.repository.ScamAlertRepository;
import com.rommies.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class AlertRulesIntegrationTest {

    @Autowired
    private AlertEvaluationService alertEvaluationService;

    @Autowired
    private ReportRepository reportRepository;

    @Autowired
    private ScamAlertRepository scamAlertRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void thresholdCountsUniqueReportersOnlyWithinConfiguredWindow() {
        User owner = createUser();
        long targetId = System.nanoTime();
        List<Report> recentReports = new ArrayList<>();
        for (int reporter = 0; reporter < 4; reporter++) {
            recentReports.add(createReport(createUser(), owner, targetId, ReportReasonCategory.SPAM));
        }
        Report expiredReport = createReport(createUser(), owner, targetId, ReportReasonCategory.SPAM);
        jdbcTemplate.update(
                "update reports set created_at = ? where id = ?",
                Timestamp.from(Instant.now().minus(Duration.ofDays(8))),
                expiredReport.getId());

        alertEvaluationService.evaluateReport(recentReports.get(3));

        assertTrue(scamAlertRepository.findFirstByTargetTypeAndTargetIdAndStatusIn(
                ReportTargetType.LISTING,
                targetId,
                List.of(ScamAlertStatus.OPEN, ScamAlertStatus.UNDER_REVIEW)).isEmpty());
        assertEquals(ReportStatus.PENDING, reportRepository.findById(expiredReport.getId()).orElseThrow().getStatus());

        Report fifthRecentReport = createReport(createUser(), owner, targetId, ReportReasonCategory.SPAM);
        alertEvaluationService.evaluateReport(fifthRecentReport);

        ScamAlert alert = scamAlertRepository.findFirstByTargetTypeAndTargetIdAndStatusIn(
                        ReportTargetType.LISTING,
                        targetId,
                        List.of(ScamAlertStatus.OPEN, ScamAlertStatus.UNDER_REVIEW))
                .orElseThrow();
        assertEquals(AlertSeverity.HIGH, alert.getSeverity());
        assertEquals(5, alert.getReportCount());
        assertEquals(ReportStatus.PENDING, reportRepository.findById(expiredReport.getId()).orElseThrow().getStatus());
        assertEquals(5, reportRepository.findByTargetTypeAndTargetIdAndStatus(
                ReportTargetType.LISTING, targetId, ReportStatus.LINKED_TO_ALERT).size());
    }

    @Test
    void databaseRejectsDuplicateActiveReportsFromSameReporterForTarget() {
        User owner = createUser();
        User reporter = createUser();
        long targetId = System.nanoTime();
        createReport(reporter, owner, targetId, ReportReasonCategory.SPAM);

        Report duplicate = new Report();
        duplicate.setReporterId(reporter.getId());
        duplicate.setTargetType(ReportTargetType.LISTING);
        duplicate.setTargetId(targetId);
        duplicate.setTargetOwnerId(owner.getId());
        duplicate.setReasonCategory(ReportReasonCategory.HARASSMENT);
        duplicate.setStatus(ReportStatus.PENDING);

        assertThrows(DataIntegrityViolationException.class, () -> reportRepository.saveAndFlush(duplicate));
    }

    @Test
    void rejectedAlertDoesNotBlockAReplacementAlertForTheSameTarget() {
        User owner = createUser();
        User originalReporter = createUser();
        long targetId = System.nanoTime();
        Report linkedReport = createReport(
                originalReporter, owner, targetId, ReportReasonCategory.SPAM);
        linkedReport.setStatus(ReportStatus.LINKED_TO_ALERT);

        ScamAlert rejectedAlert = new ScamAlert();
        rejectedAlert.setTargetType(ReportTargetType.LISTING);
        rejectedAlert.setTargetId(targetId);
        rejectedAlert.setTargetOwnerId(owner.getId());
        rejectedAlert.setSeverity(AlertSeverity.MEDIUM);
        rejectedAlert.setTriggerReason("REPORT_VOLUME_THRESHOLD");
        rejectedAlert.setReportCount(1);
        rejectedAlert.setStatus(ScamAlertStatus.REJECTED);
        rejectedAlert.setReports(new LinkedHashSet<>(List.of(linkedReport)));
        rejectedAlert = scamAlertRepository.saveAndFlush(rejectedAlert);

        Report newScamReport = createReport(
                createUser(), owner, targetId, ReportReasonCategory.SCAM_SUSPECTED);
        alertEvaluationService.evaluateReport(newScamReport);

        ScamAlert replacementAlert = scamAlertRepository.findFirstByTargetTypeAndTargetIdAndStatusIn(
                        ReportTargetType.LISTING,
                        targetId,
                        List.of(ScamAlertStatus.OPEN, ScamAlertStatus.UNDER_REVIEW))
                .orElseThrow();
        assertFalse(replacementAlert.getId().equals(rejectedAlert.getId()));
        assertEquals(ScamAlertStatus.REJECTED,
                scamAlertRepository.findById(rejectedAlert.getId()).orElseThrow().getStatus());
        assertEquals(ScamAlertStatus.OPEN, replacementAlert.getStatus());
        assertEquals(AlertSeverity.HIGH, replacementAlert.getSeverity());
        assertEquals(ReportStatus.LINKED_TO_ALERT, newScamReport.getStatus());
    }

    private User createUser() {
        String unique = UUID.randomUUID().toString();
        User user = new User();
        user.setFirebaseUid("alert-rules-" + unique);
        user.setUsername("alert-rules-" + unique);
        user.setEmail(unique + "@example.com");
        user.setRole(Role.SEEKER);
        return userRepository.saveAndFlush(user);
    }

    private Report createReport(
            User reporter,
            User owner,
            long targetId,
            ReportReasonCategory reasonCategory
    ) {
        Report report = new Report();
        report.setReporterId(reporter.getId());
        report.setTargetType(ReportTargetType.LISTING);
        report.setTargetId(targetId);
        report.setTargetOwnerId(owner.getId());
        report.setReasonCategory(reasonCategory);
        report.setStatus(ReportStatus.PENDING);
        return reportRepository.saveAndFlush(report);
    }
}
