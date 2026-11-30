package com.rommies.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record SaveMediaRequest(
    @NotBlank @Size(max = 255) String publicId,
    @NotBlank @Pattern(regexp = "image|video") String resourceType,
    @Size(max = 10) String format,
    @Positive long bytes)
    {}