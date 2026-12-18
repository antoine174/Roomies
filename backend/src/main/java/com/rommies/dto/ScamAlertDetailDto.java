package com.rommies.dto;

import com.rommies.enums.AlertSeverity;
import com.rommies.enums.ReportTargetType;
import com.rommies.enums.Role;
import com.rommies.enums.ScamAlertStatus;

import java.time.Instant;
import java.util.List;

public record ScamAlertDetailDto(
        Long id,
        ReportTargetType targetType,
        Long targetId,
        Long targetOwnerId,
        AlertSeverity severity,
        String triggerReason,
        Integer reportCount,
        ScamAlertStatus status,
        Long reviewedBy,
        String reviewNote,
        Instant resolvedAt,
        Instant createdAt,
        Instant updatedAt,
        AlertTargetSnapshotDto targetSnapshot,
        Role targetOwnerRole,
        long priorAlertCount,
        long reporterCount,
        List<LinkedAlertReportDto> linkedReports,
        String resolutionAction,
        Integer hiddenListingsCount
) {
}
