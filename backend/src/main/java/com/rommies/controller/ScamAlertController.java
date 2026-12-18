package com.rommies.controller;

import com.rommies.dto.AlertRejectionResponseDto;
import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.RejectScamAlertRequestDto;
import com.rommies.dto.ScamAlertDetailDto;
import com.rommies.dto.ScamAlertListItemDto;
import com.rommies.dto.ScamAlertSummaryDto;
import com.rommies.enums.AlertSeverity;
import com.rommies.enums.ReportTargetType;
import com.rommies.enums.ScamAlertStatus;
import com.rommies.service.AlertModerationService;
import com.rommies.service.ScamAlertQueryService;
import lombok.RequiredArgsConstructor;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/alerts")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class ScamAlertController {

    private final ScamAlertQueryService scamAlertQueryService;
    private final AlertModerationService alertModerationService;

    @GetMapping
    public Page<ScamAlertListItemDto> getAlerts(
            @RequestParam(required = false) ScamAlertStatus status,
            @RequestParam(required = false) AlertSeverity severity,
            @RequestParam(required = false) ReportTargetType targetType,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "recency") String sortBy,
            @RequestParam(defaultValue = "DESC") Sort.Direction sortDirection
    ) {
        return scamAlertQueryService.getAlerts(
                status, severity, targetType, page, size, sortBy, sortDirection);
    }

    @GetMapping("/summary")
    public ScamAlertSummaryDto getSummary() {
        return scamAlertQueryService.getSummary();
    }

    @GetMapping("/{id}")
    public ScamAlertDetailDto getAlert(@PathVariable Long id) {
        return scamAlertQueryService.getAlert(id);
    }

    @PostMapping("/{id}/reject")
    public AlertRejectionResponseDto rejectAlert(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticationDto authenticatedAdmin,
            @Valid @RequestBody RejectScamAlertRequestDto request
    ) {
        return alertModerationService.rejectAlert(id, authenticatedAdmin, request);
    }
}
