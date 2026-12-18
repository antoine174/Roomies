package com.rommies.dto;

import com.rommies.enums.AccountStatus;

import java.time.Instant;

public record AccountBanResponseDto(
        Long userId,
        AccountStatus accountStatus,
        Instant bannedAt,
        int hiddenListingsCount,
        Long alertId
) {
}
