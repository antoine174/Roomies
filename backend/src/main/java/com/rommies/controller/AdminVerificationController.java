package com.rommies.controller;

import com.rommies.dto.AdminVerificationDetailDto;
import com.rommies.dto.AdminVerificationRejectRequest;
import com.rommies.dto.AdminVerificationSummaryDto;
import com.rommies.dto.AuthenticationDto;
import com.rommies.service.AdminVerificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/admin/verifications")
@RequiredArgsConstructor
public class AdminVerificationController {

    private final AdminVerificationService adminVerificationService;

    @GetMapping("/pending")
    public List<AdminVerificationSummaryDto> getPendingVerifications(
            @AuthenticationPrincipal AuthenticationDto authDto) {
        return adminVerificationService.getPendingVerifications(authDto);
    }

    @GetMapping("/{userId}")
    public AdminVerificationDetailDto getVerificationDetail(
            @AuthenticationPrincipal AuthenticationDto authDto,
            @PathVariable Long userId) {
        return adminVerificationService.getVerificationDetail(authDto, userId);
    }

    @PostMapping("/{userId}/approve")
    public AdminVerificationDetailDto approveLister(
            @AuthenticationPrincipal AuthenticationDto authDto,
            @PathVariable Long userId) {
        return adminVerificationService.approveLister(authDto, userId);
    }

    @PostMapping("/{userId}/reject")
    public AdminVerificationDetailDto rejectLister(
            @AuthenticationPrincipal AuthenticationDto authDto,
            @PathVariable Long userId,
            @RequestBody(required = false) AdminVerificationRejectRequest request) {
        String reason = request != null ? request.reason() : null;
        return adminVerificationService.rejectLister(authDto, userId, reason);
    }
}
