package com.rommies.dto;

import java.time.Instant;

public record ReportSubmissionResponseDto(Long reportId, Instant createdAt) {
}
