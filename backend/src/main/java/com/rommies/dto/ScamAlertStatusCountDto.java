package com.rommies.dto;

import com.rommies.enums.ScamAlertStatus;

public record ScamAlertStatusCountDto(ScamAlertStatus status, Long count) {
}
