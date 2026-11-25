package com.rommies.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record UploadSignature(
    long timestamp,
    String uploadPreset,
    String folder,
    String signature,
    String apikey,
    String cloudName
) {
    @JsonProperty("apiKey")
    public String apiKey() {
        return apikey;
    }
}
