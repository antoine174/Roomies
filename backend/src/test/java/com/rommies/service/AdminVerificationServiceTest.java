package com.rommies.service;

import com.rommies.dto.AdminVerificationDetailDto;
import com.rommies.dto.AdminVerificationSummaryDto;
import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.VerificationStatusDto.VerificationState;
import com.rommies.entity.ListerGestureImage;
import com.rommies.entity.User;
import com.rommies.enums.AccountStatus;
import com.rommies.enums.Role;
import com.rommies.enums.VerificationGestureType;
import com.rommies.repository.ListerGestureImageRepository;
import com.rommies.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminVerificationServiceTest {

    @Mock UserRepository userRepository;
    @Mock ListerGestureImageRepository gestureImageRepository;
    @Mock VerificationStorageService storageService;

    private AdminVerificationService service;
    private AuthenticationDto adminAuth;
    private User admin;
    private User lister;

    @BeforeEach
    void setUp() {
        service = new AdminVerificationService(userRepository, gestureImageRepository, storageService);
        adminAuth = new AuthenticationDto("admin@rommies.com", "uid-admin");
        admin = new User(1L, "uid-admin", "admin", "admin@rommies.com", Role.ADMIN, null, null);
        admin.setAccountStatus(AccountStatus.ACTIVE);

        lister = new User(10L, "uid-lister", "host_alice", "alice@rommies.com", Role.LISTER, null, null);
        lister.setAccountStatus(AccountStatus.ACTIVE);
        lister.setVerified(false);
        lister.setGovIdImage("verification/10/gov-id");
    }

    @Test
    void getPendingVerifications_filtersIncompleteAndSortsOldestFirst() {
        User newerLister = new User(11L, "uid-lister-2", "host_bob", "bob@rommies.com", Role.LISTER, null, null);
        newerLister.setAccountStatus(AccountStatus.ACTIVE);
        newerLister.setVerified(false);
        newerLister.setGovIdImage("verification/11/gov-id");

        User partialLister = new User(12L, "uid-lister-3", "host_carol", "carol@rommies.com", Role.LISTER, null, null);
        partialLister.setAccountStatus(AccountStatus.ACTIVE);
        partialLister.setVerified(false);
        partialLister.setGovIdImage("verification/12/gov-id");

        Instant t1 = Instant.parse("2026-01-01T10:00:00Z");
        Instant t2 = Instant.parse("2026-01-01T10:05:00Z");
        Instant t3 = Instant.parse("2026-01-02T09:00:00Z");

        when(userRepository.findByFirebaseUid("uid-admin")).thenReturn(Optional.of(admin));
        when(userRepository.findUnverifiedWithGovId(Role.LISTER, AccountStatus.ACTIVE))
                .thenReturn(List.of(newerLister, partialLister, lister));
        when(gestureImageRepository.findByUserIdIn(List.of(11L, 12L, 10L))).thenReturn(List.of(
                new ListerGestureImage(1L, 10L, VerificationGestureType.PEACE_SIGN, "verification/10/peace", t1),
                new ListerGestureImage(2L, 10L, VerificationGestureType.THUMBS_UP, "verification/10/thumbs", t2),
                new ListerGestureImage(3L, 11L, VerificationGestureType.PEACE_SIGN, "verification/11/peace", t3),
                new ListerGestureImage(4L, 11L, VerificationGestureType.THUMBS_UP, "verification/11/thumbs", t3),
                new ListerGestureImage(5L, 12L, VerificationGestureType.PEACE_SIGN, "verification/12/peace", t1)
        ));

        List<AdminVerificationSummaryDto> result = service.getPendingVerifications(adminAuth);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).userId()).isEqualTo(10L);
        assertThat(result.get(0).username()).isEqualTo("host_alice");
        assertThat(result.get(0).submittedAt()).isEqualTo(t2);
        assertThat(result.get(0).verificationStatus()).isEqualTo(VerificationState.PENDING_REVIEW);
        assertThat(result.get(1).userId()).isEqualTo(11L);
        assertThat(result.get(1).submittedAt()).isEqualTo(t3);
        verifyNoInteractions(storageService);
    }

    @Test
    void getVerificationDetail_generatesSignedPreviewUrls() {
        Instant t1 = Instant.parse("2026-01-01T10:00:00Z");
        Instant t2 = Instant.parse("2026-01-01T10:05:00Z");
        ListerGestureImage peace = new ListerGestureImage(
                1L, 10L, VerificationGestureType.PEACE_SIGN, "verification/10/peace", t1);
        ListerGestureImage thumbs = new ListerGestureImage(
                2L, 10L, VerificationGestureType.THUMBS_UP, "verification/10/thumbs", t2);

        when(userRepository.findByFirebaseUid("uid-admin")).thenReturn(Optional.of(admin));
        when(userRepository.findById(10L)).thenReturn(Optional.of(lister));
        when(gestureImageRepository.findByUserId(10L)).thenReturn(List.of(thumbs, peace));
        when(storageService.generateSignedPreviewUrl("verification/10/gov-id"))
                .thenReturn("https://res.cloudinary.com/demo/image/authenticated/s--gov--/verification/10/gov-id");
        when(storageService.generateSignedPreviewUrl("verification/10/peace"))
                .thenReturn("https://res.cloudinary.com/demo/image/authenticated/s--peace--/verification/10/peace");
        when(storageService.generateSignedPreviewUrl("verification/10/thumbs"))
                .thenReturn("https://res.cloudinary.com/demo/image/authenticated/s--thumbs--/verification/10/thumbs");

        AdminVerificationDetailDto detail = service.getVerificationDetail(adminAuth, 10L);

        assertThat(detail.userId()).isEqualTo(10L);
        assertThat(detail.username()).isEqualTo("host_alice");
        assertThat(detail.email()).isEqualTo("alice@rommies.com");
        assertThat(detail.isVerified()).isFalse();
        assertThat(detail.verificationStatus()).isEqualTo(VerificationState.PENDING_REVIEW);
        assertThat(detail.govIdUrl()).contains("/s--gov--/");
        assertThat(detail.gestures()).hasSize(2);
        assertThat(detail.gestures().get(0).gestureType()).isEqualTo(VerificationGestureType.PEACE_SIGN);
        assertThat(detail.gestures().get(1).gestureType()).isEqualTo(VerificationGestureType.THUMBS_UP);
    }

    @Test
    void approveLister_flipsIsVerifiedTrue_whenSubmissionComplete() {
        ListerGestureImage peace = new ListerGestureImage(
                1L, 10L, VerificationGestureType.PEACE_SIGN, "verification/10/peace", Instant.now());
        ListerGestureImage thumbs = new ListerGestureImage(
                2L, 10L, VerificationGestureType.THUMBS_UP, "verification/10/thumbs", Instant.now());

        when(userRepository.findByFirebaseUid("uid-admin")).thenReturn(Optional.of(admin));
        when(userRepository.findById(10L)).thenReturn(Optional.of(lister));
        when(gestureImageRepository.findByUserId(10L)).thenReturn(List.of(peace, thumbs));
        when(storageService.generateSignedPreviewUrl(any())).thenReturn("https://res.cloudinary.com/demo/signed");

        AdminVerificationDetailDto detail = service.approveLister(adminAuth, 10L);

        assertThat(lister.isVerified()).isTrue();
        assertThat(detail.isVerified()).isTrue();
        assertThat(detail.verificationStatus()).isEqualTo(VerificationState.VERIFIED);
        verify(userRepository).save(lister);
    }

    @Test
    void approveLister_throws400_whenSubmissionIncomplete() {
        ListerGestureImage peace = new ListerGestureImage(
                1L, 10L, VerificationGestureType.PEACE_SIGN, "verification/10/peace", Instant.now());

        when(userRepository.findByFirebaseUid("uid-admin")).thenReturn(Optional.of(admin));
        when(userRepository.findById(10L)).thenReturn(Optional.of(lister));
        when(gestureImageRepository.findByUserId(10L)).thenReturn(List.of(peace));

        assertThatThrownBy(() -> service.approveLister(adminAuth, 10L))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));

        assertThat(lister.isVerified()).isFalse();
        verify(userRepository, never()).save(any());
    }

    @Test
    void rejectLister_resetsGovIdDeletesGesturesCleansCloudinaryAndKeepsUnverified() {
        ListerGestureImage peace = new ListerGestureImage(
                1L, 10L, VerificationGestureType.PEACE_SIGN, "verification/10/peace", Instant.now());
        ListerGestureImage thumbs = new ListerGestureImage(
                2L, 10L, VerificationGestureType.THUMBS_UP, "verification/10/thumbs", Instant.now());

        when(userRepository.findByFirebaseUid("uid-admin")).thenReturn(Optional.of(admin));
        when(userRepository.findById(10L)).thenReturn(Optional.of(lister));
        when(gestureImageRepository.findByUserId(10L)).thenReturn(List.of(peace, thumbs));

        AdminVerificationDetailDto detail = service.rejectLister(adminAuth, 10L, "Blurry ID photo");

        assertThat(lister.isVerified()).isFalse();
        assertThat(lister.getGovIdImage()).isNull();
        assertThat(detail.isVerified()).isFalse();
        assertThat(detail.verificationStatus()).isEqualTo(VerificationState.UNSUBMITTED);
        assertThat(detail.govIdUrl()).isNull();
        assertThat(detail.gestures()).isEmpty();

        verify(userRepository).save(lister);
        verify(gestureImageRepository).deleteByUserId(10L);
        verify(storageService).deletePrivateImage("verification/10/gov-id");
        verify(storageService).deletePrivateImage("verification/10/peace");
        verify(storageService).deletePrivateImage("verification/10/thumbs");
    }

    @Test
    void detailApproveReject_return404_whenUserMissingOrNotLister() {
        User seeker = new User(20L, "uid-seeker", "seeker", "s@rommies.com", Role.SEEKER, null, null);
        seeker.setAccountStatus(AccountStatus.ACTIVE);

        when(userRepository.findByFirebaseUid("uid-admin")).thenReturn(Optional.of(admin));
        when(userRepository.findById(999L)).thenReturn(Optional.empty());
        when(userRepository.findById(20L)).thenReturn(Optional.of(seeker));

        assertThatThrownBy(() -> service.getVerificationDetail(adminAuth, 999L))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
        assertThatThrownBy(() -> service.approveLister(adminAuth, 20L))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
        assertThatThrownBy(() -> service.rejectLister(adminAuth, 20L, "nope"))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
        verifyNoInteractions(storageService);
    }

    @Test
    void getPendingVerifications_rejectsNonAdminOrBannedCaller() {
        User listerCaller = new User(5L, "uid-lister", "host", "h@rommies.com", Role.LISTER, null, null);
        listerCaller.setAccountStatus(AccountStatus.ACTIVE);
        when(userRepository.findByFirebaseUid("uid-lister")).thenReturn(Optional.of(listerCaller));

        assertThatThrownBy(() -> service.getPendingVerifications(new AuthenticationDto("h@rommies.com", "uid-lister")))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));

        admin.setAccountStatus(AccountStatus.BANNED_SPAM);
        when(userRepository.findByFirebaseUid("uid-admin")).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> service.getPendingVerifications(adminAuth))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));
    }
}
