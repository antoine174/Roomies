package com.rommies.service;

import com.rommies.dto.AlertRejectionResponseDto;
import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.RejectScamAlertRequestDto;
import com.rommies.entity.ModerationAuditLog;
import com.rommies.entity.ScamAlert;
import com.rommies.entity.User;
import com.rommies.enums.Role;
import com.rommies.enums.ScamAlertStatus;
import com.rommies.repository.ModerationAuditLogRepository;
import com.rommies.repository.ReportRepository;
import com.rommies.repository.ScamAlertRepository;
import com.rommies.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Map;

@Service
public class AlertModerationService {

    private final ScamAlertRepository scamAlertRepository;
    private final ReportRepository reportRepository;
    private final UserRepository userRepository;
    private final ModerationAuditLogRepository moderationAuditLogRepository;

    public AlertModerationService(
            ScamAlertRepository scamAlertRepository,
            ReportRepository reportRepository,
            UserRepository userRepository,
            ModerationAuditLogRepository moderationAuditLogRepository
    ) {
        this.scamAlertRepository = scamAlertRepository;
        this.reportRepository = reportRepository;
        this.userRepository = userRepository;
        this.moderationAuditLogRepository = moderationAuditLogRepository;
    }

    @Transactional
    public AlertRejectionResponseDto rejectAlert(
            Long alertId,
            AuthenticationDto authenticatedAdmin,
            RejectScamAlertRequestDto request
    ) {
        if (authenticatedAdmin == null
                || authenticatedAdmin.getFirebaseUid() == null
                || authenticatedAdmin.getFirebaseUid().isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated");
        }

        User admin = userRepository.findByFirebaseUid(authenticatedAdmin.getFirebaseUid())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin account not found"));
        if (admin.getRole() != Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin role required");
        }
        ScamAlert alert = scamAlertRepository.findByIdForUpdate(alertId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Scam alert not found"));
        if (alert.getStatus() != ScamAlertStatus.OPEN && alert.getStatus() != ScamAlertStatus.UNDER_REVIEW) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only active alerts can be rejected");
        }

        Instant resolvedAt = Instant.now();
        String comment = request.comment() == null ? null : request.comment().trim();
        String reviewNote = request.reason().name();
        if (comment != null && !comment.isBlank()) {
            reviewNote += ": " + comment;
        }

        alert.setStatus(ScamAlertStatus.REJECTED);
        alert.setReviewedBy(admin.getId());
        alert.setReviewNote(reviewNote);
        alert.setResolvedAt(resolvedAt);
        scamAlertRepository.save(alert);
        reportRepository.dismissLinkedReports(alertId);

        Map<String, Object> metadata = comment == null || comment.isBlank()
                ? Map.of()
                : Map.of("comment", comment);
        moderationAuditLogRepository.save(new ModerationAuditLog(
                admin.getId(),
                "ALERT_REJECTED",
                alert.getTargetType().name(),
                alert.getTargetId(),
                alert.getId(),
                request.reason().name(),
                metadata
        ));

        return new AlertRejectionResponseDto(alert.getId(), alert.getStatus(), resolvedAt);
    }
}
