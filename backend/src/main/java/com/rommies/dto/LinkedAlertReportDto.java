package com.rommies.dto;

import com.rommies.enums.ReportReasonCategory;
import com.rommies.enums.ReportStatus;

import java.time.Instant;

public record LinkedAlertReportDto(
        Long reportId,
        Long reporterId,
        String reporterUsername,
        ReportReasonCategory reasonCategory,
        String details,
        ReportStatus status,
        Instant createdAt
) {
}
