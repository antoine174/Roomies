package com.rommies.dto;

import com.rommies.enums.BanDesignation;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BanAccountRequestDto(
        @NotNull BanDesignation designation,
        @NotBlank @Size(max = 2000) String reason,
        Long alertId
) {
}
