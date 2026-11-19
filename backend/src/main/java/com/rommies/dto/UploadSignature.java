package com.rommies.dto;

public record UploadSignature(
    long timestamp,
    String uploadPreset,
    String folder,
    String signature,
    String apikey,
    String cloudName
) {}
