package com.rommies.dto;

public record SaveMediaRequest(
    String publicId,
    String resourceType,
    String format,
    long bytes
){}
