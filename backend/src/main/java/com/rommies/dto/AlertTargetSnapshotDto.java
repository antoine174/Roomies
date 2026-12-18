package com.rommies.dto;

import com.rommies.enums.ReportTargetType;
import com.rommies.enums.Role;

import java.math.BigDecimal;
import java.time.Instant;

public record AlertTargetSnapshotDto(
        ReportTargetType targetType,
        Long targetId,
        String displayName,
        String description,
        Long ownerId,
        String ownerDisplayName,
        Role ownerRole,
        BigDecimal price,
        String listingType,
        String listingStatus,
        String addressDetails,
        Long listingId,
        Instant targetCreatedAt
) {
}
