package com.rommies.service;

import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.BanAccountRequestDto;
import com.rommies.entity.ScamAlert;
import com.rommies.entity.User;
import com.rommies.enums.AccountStatus;
import com.rommies.enums.AlertSeverity;
import com.rommies.enums.ReportTargetType;
import com.rommies.enums.Role;
import com.rommies.enums.ScamAlertStatus;
import com.rommies.repository.ListingRepository;
import com.rommies.repository.ModerationAuditLogRepository;
import com.rommies.repository.ReportRepository;
import com.rommies.repository.ScamAlertRepository;
import com.rommies.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AccountBanServiceTest {

    private UserRepository userRepository;
    private ListingRepository listingRepository;
    private ScamAlertRepository scamAlertRepository;
    private ReportRepository reportRepository;
    private ModerationAuditLogRepository auditLogRepository;
    private ApplicationEventPublisher eventPublisher;
    private AccountBanService service;
    private User admin;
    private User target;
    private ScamAlert alert;
    private final AuthenticationDto principal = new AuthenticationDto("admin@example.com", "admin-uid");

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        listingRepository = mock(ListingRepository.class);
        scamAlertRepository = mock(ScamAlertRepository.class);
        reportRepository = mock(ReportRepository.class);
        auditLogRepository = mock(ModerationAuditLogRepository.class);
        eventPublisher = mock(ApplicationEventPublisher.class);
        service = new AccountBanService(
                userRepository, listingRepository, scamAlertRepository, reportRepository, auditLogRepository,
                eventPublisher);

        admin = new User();
        admin.setId(2L);
        admin.setRole(Role.ADMIN);
        target = new User();
        target.setId(9L);
        target.setRole(Role.SEEKER);
        target.setAccountStatus(AccountStatus.ACTIVE);
        target.setTokenVersion(3);

        alert = new ScamAlert();
        alert.setId(7L);
        alert.setTargetType(ReportTargetType.ACCOUNT);
        alert.setTargetId(9L);
        alert.setTargetOwnerId(9L);
        alert.setSeverity(AlertSeverity.HIGH);
        alert.setStatus(ScamAlertStatus.UNDER_REVIEW);

        when(userRepository.findByFirebaseUid("admin-uid")).thenReturn(Optional.of(admin));
        when(userRepository.findByIdForUpdate(9L)).thenReturn(Optional.of(target));
        when(scamAlertRepository.findById(7L)).thenReturn(Optional.of(alert));
        when(listingRepository.hideApprovedListingsByOwnerId(
                org.mockito.ArgumentMatchers.eq(9L),
                org.mockito.ArgumentMatchers.eq("Confirmed spam"),
                org.mockito.ArgumentMatchers.any()))
                .thenReturn(2);
    }

    @Test
    void seekerBanUpdatesAccountListingsAlertReportsAndAuditLog() {
        when(scamAlertRepository.findActiveByTargetOwnerIdForUpdate(
                org.mockito.ArgumentMatchers.eq(9L), org.mockito.ArgumentMatchers.any()))
                .thenReturn(java.util.List.of(alert));

        var result = service.banAccount(9L, principal,
                new BanAccountRequestDto(com.rommies.enums.BanDesignation.SPAM, " Confirmed spam ", 7L));

        assertEquals(9L, result.userId());
        assertEquals(AccountStatus.BANNED_SPAM, result.accountStatus());
        assertEquals(2, result.hiddenListingsCount());
        assertEquals(7L, result.alertId());
        assertNotNull(result.bannedAt());
        assertEquals(AccountStatus.BANNED_SPAM, target.getAccountStatus());
        assertEquals(2L, target.getBannedBy());
        assertEquals("Confirmed spam", target.getBanReason());
        assertEquals(4, target.getTokenVersion());
        assertEquals(ScamAlertStatus.ACTION_TAKEN, alert.getStatus());
        assertEquals(2L, alert.getReviewedBy());
        assertEquals(result.bannedAt(), alert.getResolvedAt());

        verify(userRepository).save(target);
        verify(listingRepository).hideApprovedListingsByOwnerId(9L, "Confirmed spam", result.bannedAt());
        verify(scamAlertRepository).saveAll(java.util.List.of(alert));
        verify(reportRepository).resolveLinkedReportsByAlertIds(java.util.List.of(7L));
        verify(auditLogRepository).save(argThat(audit ->
                audit.getActionType().equals("SEEKER_MARKED_SPAM")
                        && audit.getTargetEntityType().equals("ACCOUNT")
                        && audit.getTargetEntityId().equals(9L)
                        && audit.getAlertId().equals(7L)
                        && audit.getReason().equals("Confirmed spam")
                        && audit.getMetadataJson().get("hiddenListingCount").equals(2)));
        verify(eventPublisher).publishEvent((Object) new AccountBannedEvent(target.getFirebaseUid()));
    }

    @Test
    void listerBanUsesScammerDesignation() {
        target.setRole(Role.LISTER);
        var result = service.banAccount(9L, principal,
                new BanAccountRequestDto(com.rommies.enums.BanDesignation.SCAMMER, "Scam listing", null));

        assertEquals(AccountStatus.BANNED_SCAMMER, result.accountStatus());
        verify(auditLogRepository).save(argThat(audit ->
                audit.getActionType().equals("LISTER_MARKED_SCAMMER")));
        verify(scamAlertRepository, never()).save(alert);
        verify(reportRepository, never()).resolveLinkedReports(7L);
    }

    @Test
    void rejectsAdminTargetWithoutChangingAnything() {
        target.setRole(Role.ADMIN);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.banAccount(9L, principal,
                        new BanAccountRequestDto(com.rommies.enums.BanDesignation.SPAM, "reason", 7L)));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(userRepository, never()).save(target);
        verify(listingRepository, never()).hideApprovedListingsByOwnerId(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsAlreadyBannedAccountWithoutChangingAnything() {
        target.setAccountStatus(AccountStatus.BANNED_SPAM);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.banAccount(9L, principal,
                        new BanAccountRequestDto(com.rommies.enums.BanDesignation.SPAM, "reason", 7L)));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(userRepository, never()).save(target);
        verify(scamAlertRepository, never()).save(alert);
    }

    @Test
    void rejectsDesignationThatDoesNotMatchTargetRole() {
        target.setRole(Role.LISTER);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.banAccount(9L, principal,
                        new BanAccountRequestDto(com.rommies.enums.BanDesignation.SPAM, "reason", null)));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(userRepository, never()).save(target);
        verify(listingRepository, never()).hideApprovedListingsByOwnerId(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsAlertForDifferentAccount() {
        alert.setTargetOwnerId(11L);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.banAccount(9L, principal,
                        new BanAccountRequestDto(com.rommies.enums.BanDesignation.SPAM, "reason", 7L)));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(userRepository, never()).save(target);
        verify(listingRepository, never()).hideApprovedListingsByOwnerId(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any());
    }
}
