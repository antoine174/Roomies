package com.rommies.dto;

import com.rommies.enums.AlertSeverity;

public record ScamAlertSeverityCountDto(AlertSeverity severity, Long count) {
}
