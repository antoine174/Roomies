package com.rommies.service;

import com.rommies.dto.AlertTargetSnapshotDto;
import com.rommies.dto.ScamAlertDetailDto;
import com.rommies.dto.ScamAlertListItemDto;
import com.rommies.dto.ScamAlertSeverityCountDto;
import com.rommies.dto.ScamAlertStatusCountDto;
import com.rommies.dto.ScamAlertSummaryDto;
import com.rommies.entity.ScamAlert;
import com.rommies.entity.User;
import com.rommies.enums.AlertSeverity;
import com.rommies.enums.ReportTargetType;
import com.rommies.enums.ScamAlertStatus;
import com.rommies.repository.CommentRepository;
import com.rommies.repository.ListingRepository;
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
import java.util.List;
import java.util.Map;

@Service
public class ScamAlertQueryService {

    private final ScamAlertRepository scamAlertRepository;
    private final UserRepository userRepository;
    private final ListingRepository listingRepository;
    private final CommentRepository commentRepository;

    public ScamAlertQueryService(
            ScamAlertRepository scamAlertRepository,
            UserRepository userRepository,
            ListingRepository listingRepository,
            CommentRepository commentRepository
    ) {
        this.scamAlertRepository = scamAlertRepository;
        this.userRepository = userRepository;
        this.listingRepository = listingRepository;
        this.commentRepository = commentRepository;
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
        return scamAlertRepository.searchAlerts(
                        status, severity, targetType, sortBy, sortDirection.isAscending(), pageable)
                .map(this::toListItem);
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
                getTargetSnapshot(alert),
                scamAlertRepository.countDistinctReportersByAlertId(alert.getId())
        );
    }

    private ScamAlertListItemDto toListItem(ScamAlert alert) {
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
                alert.getUpdatedAt()
        );
    }

    private AlertTargetSnapshotDto getTargetSnapshot(ScamAlert alert) {
        String ownerDisplayName = userRepository.findById(alert.getTargetOwnerId())
                .map(User::getUsername)
                .orElse(null);
        return switch (alert.getTargetType()) {
            case LISTING -> listingRepository.findById(alert.getTargetId())
                    .map(listing -> new AlertTargetSnapshotDto(
                            alert.getTargetType(),
                            alert.getTargetId(),
                            listing.getTitle(),
                            listing.getRentalTerms(),
                            alert.getTargetOwnerId(),
                            ownerDisplayName
                    ))
                    .orElseGet(() -> missingTargetSnapshot(alert, ownerDisplayName));
            case ACCOUNT -> userRepository.findById(alert.getTargetId())
                    .map(user -> new AlertTargetSnapshotDto(
                            alert.getTargetType(),
                            alert.getTargetId(),
                            user.getUsername(),
                            null,
                            alert.getTargetOwnerId(),
                            ownerDisplayName
                    ))
                    .orElseGet(() -> missingTargetSnapshot(alert, ownerDisplayName));
            case COMMENT -> commentRepository.findById(alert.getTargetId())
                    .map(comment -> new AlertTargetSnapshotDto(
                            alert.getTargetType(),
                            alert.getTargetId(),
                            ownerDisplayName,
                            comment.getContent(),
                            alert.getTargetOwnerId(),
                            ownerDisplayName
                    ))
                    .orElseGet(() -> missingTargetSnapshot(alert, ownerDisplayName));
        };
    }

    private AlertTargetSnapshotDto missingTargetSnapshot(ScamAlert alert, String ownerDisplayName) {
        return new AlertTargetSnapshotDto(
                alert.getTargetType(),
                alert.getTargetId(),
                null,
                null,
                alert.getTargetOwnerId(),
                ownerDisplayName
        );
    }
}
