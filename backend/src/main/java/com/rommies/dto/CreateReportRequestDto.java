package com.rommies.dto;

import com.rommies.enums.ReportReasonCategory;
import com.rommies.enums.ReportTargetType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateReportRequestDto(
        @NotNull ReportTargetType targetType,
        @NotNull @Positive Long targetId,
        @NotNull ReportReasonCategory reasonCategory,
        @Size(max = 2000) String details
) {
}
