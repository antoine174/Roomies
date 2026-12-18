package com.rommies.dto;

import com.rommies.enums.AlertRejectionReason;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RejectScamAlertRequestDto(
        @NotNull AlertRejectionReason reason,
        @Size(max = 2000) String comment
) {
}
