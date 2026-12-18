package com.rommies.dto;

import com.rommies.enums.AlertSeverity;
import com.rommies.enums.ScamAlertStatus;

import java.util.Map;

public record ScamAlertSummaryDto(
        Map<ScamAlertStatus, Long> byStatus,
        Map<AlertSeverity, Long> bySeverity
) {
}
