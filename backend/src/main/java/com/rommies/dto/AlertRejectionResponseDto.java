package com.rommies.dto;

import com.rommies.enums.ScamAlertStatus;

import java.time.Instant;

public record AlertRejectionResponseDto(
        Long alertId,
        ScamAlertStatus status,
        Instant resolvedAt
) {
}
