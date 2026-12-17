package com.rommies.dto;

import com.rommies.enums.ReportTargetType;

public record AlertTargetSnapshotDto(
        ReportTargetType targetType,
        Long targetId,
        String displayName,
        String description,
        Long ownerId,
        String ownerDisplayName
) {
}
