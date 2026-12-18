package com.rommies.service;

import com.rommies.dto.AlertTargetSnapshotDto;
import com.rommies.dto.LinkedAlertReportDto;
import com.rommies.dto.ScamAlertDetailDto;
import com.rommies.dto.ScamAlertListItemDto;
import com.rommies.dto.ScamAlertSeverityCountDto;
import com.rommies.dto.ScamAlertStatusCountDto;
import com.rommies.dto.ScamAlertSummaryDto;
import com.rommies.entity.ModerationAuditLog;
import com.rommies.entity.ScamAlert;
import com.rommies.entity.User;
import com.rommies.enums.AlertSeverity;
import com.rommies.enums.ReportTargetType;
import com.rommies.enums.ScamAlertStatus;
import com.rommies.enums.Role;
import com.rommies.repository.CommentRepository;
import com.rommies.repository.ListingRepository;
import com.rommies.repository.ModerationAuditLogRepository;
import com.rommies.repository.ReportRepository;
import com.rommies.repository.ScamAlertRepository;
import com.rommies.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ScamAlertQueryService {

    private final ScamAlertRepository scamAlertRepository;
    private final UserRepository userRepository;
    private final ListingRepository listingRepository;
    private final CommentRepository commentRepository;
    private final ReportRepository reportRepository;
    private final ModerationAuditLogRepository moderationAuditLogRepository;

    public ScamAlertQueryService(
            ScamAlertRepository scamAlertRepository,
            UserRepository userRepository,
            ListingRepository listingRepository,
            CommentRepository commentRepository,
            ReportRepository reportRepository,
            ModerationAuditLogRepository moderationAuditLogRepository
    ) {
        this.scamAlertRepository = scamAlertRepository;
        this.userRepository = userRepository;
        this.listingRepository = listingRepository;
        this.commentRepository = commentRepository;
        this.reportRepository = reportRepository;
        this.moderationAuditLogRepository = moderationAuditLogRepository;
    }

    @Transactional(readOnly = true)
    public Page<ScamAlertListItemDto> getAlerts(
            ScamAlertStatus status,
            AlertSeverity severity,
            ReportTargetType targetType,
            int page,
            int size,
            String sortBy,
            Sort.Direction sortDirection
    ) {
        if (!"severity".equals(sortBy) && !"recency".equals(sortBy)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "sortBy must be severity or recency");
        }

        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50));
        Page<ScamAlert> alerts = scamAlertRepository.searchAlerts(
                status, severity, targetType, sortBy, sortDirection.isAscending(), pageable);
        List<Long> ownerIds = alerts.getContent().stream()
                .map(ScamAlert::getTargetOwnerId)
                .distinct()
                .toList();
        List<Long> alertIds = alerts.getContent().stream()
                .map(ScamAlert::getId)
                .toList();

        Map<Long, User> ownersById = new HashMap<>();
        userRepository.findAllById(ownerIds).forEach(owner -> ownersById.put(owner.getId(), owner));

        Map<Long, ModerationAuditLog> auditByAlertId = new HashMap<>();
        if (!alertIds.isEmpty()) {
            for (ModerationAuditLog audit : moderationAuditLogRepository
                    .findByAlertIdInOrderByCreatedAtDesc(alertIds)) {
                auditByAlertId.putIfAbsent(audit.getAlertId(), audit);
            }
        }

        return alerts.map(alert -> toListItem(
                alert,
                ownersById.get(alert.getTargetOwnerId()),
                auditByAlertId.get(alert.getId())));
    }

    @Transactional(readOnly = true)
    public ScamAlertSummaryDto getSummary() {
        Map<ScamAlertStatus, Long> statusCounts = new EnumMap<>(ScamAlertStatus.class);
        for (ScamAlertStatus status : ScamAlertStatus.values()) {
            statusCounts.put(status, 0L);
        }
        for (ScamAlertStatusCountDto count : scamAlertRepository.countAlertsByStatus()) {
            statusCounts.put(count.status(), count.count());
        }

        Map<AlertSeverity, Long> severityCounts = new EnumMap<>(AlertSeverity.class);
        for (AlertSeverity severity : AlertSeverity.values()) {
            severityCounts.put(severity, 0L);
        }
        for (ScamAlertSeverityCountDto count : scamAlertRepository.countAlertsBySeverity()) {
            severityCounts.put(count.severity(), count.count());
        }
        return new ScamAlertSummaryDto(statusCounts, severityCounts);
    }

    @Transactional(readOnly = true)
    public ScamAlertDetailDto getAlert(Long id) {
        ScamAlert alert = scamAlertRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Scam alert not found"));
        AlertTargetSnapshotDto targetSnapshot = getTargetSnapshot(alert);
        ModerationAuditLog resolutionAudit = moderationAuditLogRepository
                .findFirstByAlertIdOrderByCreatedAtDesc(alert.getId())
                .orElse(null);
        return new ScamAlertDetailDto(
                alert.getId(),
                alert.getTargetType(),
                alert.getTargetId(),
                alert.getTargetOwnerId(),
                alert.getSeverity(),
                alert.getTriggerReason(),
                alert.getReportCount(),
                alert.getStatus(),
                alert.getReviewedBy(),
                alert.getReviewNote(),
                alert.getResolvedAt(),
                alert.getCreatedAt(),
                alert.getUpdatedAt(),
                targetSnapshot,
                targetSnapshot.ownerRole(),
                scamAlertRepository.countByTargetOwnerIdAndIdNot(alert.getTargetOwnerId(), alert.getId()),
                scamAlertRepository.countDistinctReportersByAlertId(alert.getId()),
                reportRepository.findLinkedReportsByAlertId(alert.getId()),
                resolutionAudit == null ? null : resolutionAudit.getActionType(),
                getHiddenListingsCount(resolutionAudit)
        );
    }

    private ScamAlertListItemDto toListItem(
            ScamAlert alert,
            User targetOwner,
            ModerationAuditLog resolutionAudit
    ) {
        return new ScamAlertListItemDto(
                alert.getId(),
                alert.getTargetType(),
                alert.getTargetId(),
                alert.getTargetOwnerId(),
                alert.getSeverity(),
                alert.getTriggerReason(),
                alert.getReportCount(),
                alert.getStatus(),
                alert.getCreatedAt(),
                alert.getUpdatedAt(),
                targetOwner == null ? null : targetOwner.getAccountStatus(),
                resolutionAudit == null ? null : resolutionAudit.getActionType(),
                getHiddenListingsCount(resolutionAudit)
        );
    }

    private Integer getHiddenListingsCount(ModerationAuditLog audit) {
        if (audit == null || audit.getMetadataJson() == null) {
            return null;
        }
        Object value = audit.getMetadataJson().get("hiddenListingCount");
        return value instanceof Number number ? number.intValue() : null;
    }

    private AlertTargetSnapshotDto getTargetSnapshot(ScamAlert alert) {
        User owner = userRepository.findById(alert.getTargetOwnerId()).orElse(null);
        String ownerDisplayName = owner == null ? null : owner.getUsername();
        Role ownerRole = owner == null ? null : owner.getRole();
        return switch (alert.getTargetType()) {
            case LISTING -> listingRepository.findById(alert.getTargetId())
                    .map(listing -> new AlertTargetSnapshotDto(
                            alert.getTargetType(),
                            alert.getTargetId(),
                            listing.getTitle(),
                            listing.getRentalTerms(),
                            alert.getTargetOwnerId(),
                            ownerDisplayName,
                            ownerRole,
                            listing.getPrice(),
                            listing.getType().name(),
                            listing.getStatus().name(),
                            listing.getAddressDetails(),
                            null,
                            null
                    ))
                    .orElseGet(() -> missingTargetSnapshot(alert, ownerDisplayName, ownerRole));
            case ACCOUNT -> userRepository.findById(alert.getTargetId())
                    .map(user -> new AlertTargetSnapshotDto(
                            alert.getTargetType(),
                            alert.getTargetId(),
                            user.getUsername(),
                            null,
                            alert.getTargetOwnerId(),
                            ownerDisplayName,
                            user.getRole(),
                            null,
                            null,
                            null,
                            null,
                            null,
                            null
                    ))
                    .orElseGet(() -> missingTargetSnapshot(alert, ownerDisplayName, ownerRole));
            case COMMENT -> commentRepository.findById(alert.getTargetId())
                    .map(comment -> new AlertTargetSnapshotDto(
                            alert.getTargetType(),
                            alert.getTargetId(),
                            ownerDisplayName,
                            comment.getContent(),
                            alert.getTargetOwnerId(),
                            ownerDisplayName,
                            ownerRole,
                            null,
                            null,
                            null,
                            null,
                            comment.getListingId(),
                            comment.getCreatedAt()
                    ))
                    .orElseGet(() -> missingTargetSnapshot(alert, ownerDisplayName, ownerRole));
        };
    }

    private AlertTargetSnapshotDto missingTargetSnapshot(
            ScamAlert alert,
            String ownerDisplayName,
            Role ownerRole
    ) {
        return new AlertTargetSnapshotDto(
                alert.getTargetType(),
                alert.getTargetId(),
                null,
                null,
                alert.getTargetOwnerId(),
                ownerDisplayName,
                ownerRole,
                null,
                null,
                null,
                null,
                null,
                null
        );
    }
}
