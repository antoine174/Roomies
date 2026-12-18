package com.rommies.dto;

import com.rommies.enums.AlertSeverity;
import com.rommies.enums.AccountStatus;
import com.rommies.enums.ReportTargetType;
import com.rommies.enums.ScamAlertStatus;

import java.time.Instant;

public record ScamAlertListItemDto(
        Long id,
        ReportTargetType targetType,
        Long targetId,
        Long targetOwnerId,
        AlertSeverity severity,
        String triggerReason,
        Integer reportCount,
        ScamAlertStatus status,
        Instant createdAt,
        Instant updatedAt,
        AccountStatus targetOwnerAccountStatus,
        String resolutionAction,
        Integer hiddenListingsCount
) {
}
