package com.rommies.controller;

import com.rommies.dto.AccountBanResponseDto;
import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.BanAccountRequestDto;
import com.rommies.service.AccountBanService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/users")
public class AdminUserModerationController {

    private final AccountBanService accountBanService;

    public AdminUserModerationController(AccountBanService accountBanService) {
        this.accountBanService = accountBanService;
    }

    @PostMapping("/{userId}/ban")
    @PreAuthorize("hasRole('ADMIN')")
    public AccountBanResponseDto banUser(
            @PathVariable Long userId,
            @AuthenticationPrincipal AuthenticationDto authenticatedAdmin,
            @Valid @RequestBody BanAccountRequestDto request
    ) {
        return accountBanService.banAccount(userId, authenticatedAdmin, request);
    }
}
