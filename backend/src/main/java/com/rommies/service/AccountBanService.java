package com.rommies.service;

import com.rommies.dto.AccountBanResponseDto;
import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.BanAccountRequestDto;
import com.rommies.entity.ModerationAuditLog;
import com.rommies.entity.ScamAlert;
import com.rommies.entity.User;
import com.rommies.enums.AccountStatus;
import com.rommies.enums.BanDesignation;
import com.rommies.enums.Role;
import com.rommies.enums.ScamAlertStatus;
import com.rommies.repository.ListingRepository;
import com.rommies.repository.ModerationAuditLogRepository;
import com.rommies.repository.ReportRepository;
import com.rommies.repository.ScamAlertRepository;
import com.rommies.repository.UserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class AccountBanService {

    private static final List<ScamAlertStatus> ACTIVE_ALERT_STATUSES =
            List.of(ScamAlertStatus.OPEN, ScamAlertStatus.UNDER_REVIEW);

    private final UserRepository userRepository;
    private final ListingRepository listingRepository;
    private final ScamAlertRepository scamAlertRepository;
    private final ReportRepository reportRepository;
    private final ModerationAuditLogRepository moderationAuditLogRepository;
    private final ApplicationEventPublisher eventPublisher;

    public AccountBanService(
            UserRepository userRepository,
            ListingRepository listingRepository,
            ScamAlertRepository scamAlertRepository,
            ReportRepository reportRepository,
            ModerationAuditLogRepository moderationAuditLogRepository,
            ApplicationEventPublisher eventPublisher
    ) {
        this.userRepository = userRepository;
        this.listingRepository = listingRepository;
        this.scamAlertRepository = scamAlertRepository;
        this.reportRepository = reportRepository;
        this.moderationAuditLogRepository = moderationAuditLogRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public AccountBanResponseDto banAccount(
            Long targetUserId,
            AuthenticationDto authenticatedAdmin,
            BanAccountRequestDto request
    ) {
        if (authenticatedAdmin == null
                || authenticatedAdmin.getFirebaseUid() == null
                || authenticatedAdmin.getFirebaseUid().isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated");
        }
        if (request == null || request.reason() == null || request.reason().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ban reason is required");
        }

        User admin = userRepository.findByFirebaseUid(authenticatedAdmin.getFirebaseUid())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin account not found"));
        if (admin.getRole() != Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin role required");
        }

        User target = userRepository.findByIdForUpdate(targetUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        if (target.getRole() == Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin accounts cannot be banned");
        }
        if (target.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "User is already banned");
        }

        AccountStatus banStatus;
        String auditAction;
        if (target.getRole() == Role.SEEKER) {
            if (request.designation() != BanDesignation.SPAM) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Seekers can only be designated as SPAM");
            }
            banStatus = AccountStatus.BANNED_SPAM;
            auditAction = "SEEKER_MARKED_SPAM";
        } else if (target.getRole() == Role.LISTER) {
            if (request.designation() != BanDesignation.SCAMMER) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Listers can only be designated as SCAMMER");
            }
            banStatus = AccountStatus.BANNED_SCAMMER;
            auditAction = "LISTER_MARKED_SCAMMER";
        } else {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "User role cannot be banned");
        }

        List<ScamAlert> activeAlerts = scamAlertRepository
                .findActiveByTargetOwnerIdForUpdate(targetUserId, ACTIVE_ALERT_STATUSES);

        Long alertId = request.alertId();
        if (alertId != null) {
            boolean foundActive = activeAlerts.stream()
                    .anyMatch(activeAlert -> alertId.equals(activeAlert.getId()));
            if (!foundActive) {
                ScamAlert requestedAlert = scamAlertRepository.findById(alertId)
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Scam alert not found"));
                if (!targetUserId.equals(requestedAlert.getTargetOwnerId())) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Alert does not belong to this user");
                }
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Only active alerts can be actioned");
            }
        }

        Instant bannedAt = Instant.now();
        String normalizedReason = request.reason().trim();
        target.setAccountStatus(banStatus);
        target.setBannedAt(bannedAt);
        target.setBannedBy(admin.getId());
        target.setBanReason(normalizedReason);
        target.setTokenVersion(Math.incrementExact(target.getTokenVersion()));
        userRepository.save(target);

        int hiddenListingCount = listingRepository.hideApprovedAndPendingListingsByOwnerId(
                targetUserId, normalizedReason, bannedAt);

        String autoResolvedNote = (alertId != null)
                ? "Auto-resolved: user banned via alert #" + alertId + " — " + normalizedReason
                : "Auto-resolved: user banned — " + normalizedReason;

        List<Long> resolvedAlertIds = new ArrayList<>(activeAlerts.size());
        for (ScamAlert activeAlert : activeAlerts) {
            boolean isTriggeringAlert = alertId != null && alertId.equals(activeAlert.getId());
            activeAlert.setStatus(ScamAlertStatus.ACTION_TAKEN);
            activeAlert.setReviewedBy(admin.getId());
            activeAlert.setReviewNote(isTriggeringAlert ? normalizedReason : autoResolvedNote);
            activeAlert.setResolvedAt(bannedAt);
            resolvedAlertIds.add(activeAlert.getId());
        }

        if (!resolvedAlertIds.isEmpty()) {
            scamAlertRepository.saveAll(activeAlerts);
            reportRepository.resolveLinkedReportsByAlertIds(resolvedAlertIds);
        }

        moderationAuditLogRepository.save(new ModerationAuditLog(
                admin.getId(),
                auditAction,
                "ACCOUNT",
                targetUserId,
                alertId,
                normalizedReason,
                Map.of(
                        "hiddenListingCount", hiddenListingCount,
                        "resolvedAlertCount", resolvedAlertIds.size(),
                        "resolvedAlertIds", resolvedAlertIds
                )
        ));
        eventPublisher.publishEvent(new AccountBannedEvent(target.getFirebaseUid()));

        return new AccountBanResponseDto(targetUserId, banStatus, bannedAt, hiddenListingCount, alertId);
    }
}
