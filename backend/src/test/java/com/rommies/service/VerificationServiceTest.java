package com.rommies.service;

import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.VerificationStatusDto;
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
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VerificationServiceTest {

    private static final byte[] JPEG_BYTES = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 1, 2};
    private static final byte[] PNG_BYTES = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0};
    private static final byte[] WEBP_BYTES = new byte[]{'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P', 0};

    @Mock UserRepository userRepository;
    @Mock ListerGestureImageRepository gestureImageRepository;
    @Mock VerificationStorageService storageService;

    private VerificationService service;
    private AuthenticationDto listerAuth;
    private User lister;

    @BeforeEach
    void setUp() {
        service = new VerificationService(userRepository, gestureImageRepository, storageService);
        listerAuth = new AuthenticationDto("host@rommies.com", "uid-lister");
        lister = new User(10L, "uid-lister", "host", "host@rommies.com", Role.LISTER, null, null);
        lister.setAccountStatus(AccountStatus.ACTIVE);
        lister.setVerified(false);
    }

    @Test
    void uploadGovId_savesPrivatePublicId_keepsIsVerifiedFalse_andCleansOldAsset() {
        lister.setGovIdImage("verification/10/old-id");
        when(userRepository.findByFirebaseUid("uid-lister")).thenReturn(Optional.of(lister));
        when(storageService.uploadPrivateImage(eq(10L), any())).thenReturn("verification/10/new-id");
        when(gestureImageRepository.findByUserId(10L)).thenReturn(List.of());

        MockMultipartFile file = new MockMultipartFile("file", "id.jpg", "image/jpeg", JPEG_BYTES);
        VerificationStatusDto status = service.uploadGovId(listerAuth, file);

        assertThat(lister.getGovIdImage()).isEqualTo("verification/10/new-id");
        assertThat(lister.isVerified()).isFalse();
        assertThat(status.hasGovId()).isTrue();
        assertThat(status.isVerified()).isFalse();
        assertThat(status.verificationStatus()).isEqualTo(VerificationState.UNSUBMITTED);
        verify(userRepository).save(lister);
        verify(storageService).deletePrivateImage("verification/10/old-id");
    }

    @Test
    void uploadGestureImage_upsertsAndReturnsPendingReviewWhenAllDocumentsSubmitted() {
        lister.setGovIdImage("verification/10/id-1");
        ListerGestureImage existingPeace = new ListerGestureImage(
                1L, 10L, VerificationGestureType.PEACE_SIGN, "verification/10/peace-1", null);
        ListerGestureImage savedThumbs = new ListerGestureImage(
                2L, 10L, VerificationGestureType.THUMBS_UP, "verification/10/thumbs-1", null);

        when(userRepository.findByFirebaseUid("uid-lister")).thenReturn(Optional.of(lister));
        when(gestureImageRepository.findByUserIdAndGestureType(10L, VerificationGestureType.THUMBS_UP))
                .thenReturn(Optional.empty());
        when(storageService.uploadPrivateImage(eq(10L), any())).thenReturn("verification/10/thumbs-1");
        when(gestureImageRepository.findByUserId(10L)).thenReturn(List.of(existingPeace, savedThumbs));

        MockMultipartFile file = new MockMultipartFile("file", "thumbs.png", "image/png", PNG_BYTES);
        VerificationStatusDto status = service.uploadGestureImage(
                listerAuth, VerificationGestureType.THUMBS_UP, file);

        ArgumentCaptor<ListerGestureImage> captor = ArgumentCaptor.forClass(ListerGestureImage.class);
        verify(gestureImageRepository).save(captor.capture());
        assertThat(captor.getValue().getPublicId()).isEqualTo("verification/10/thumbs-1");
        assertThat(lister.isVerified()).isFalse();
        assertThat(status.verificationStatus()).isEqualTo(VerificationState.PENDING_REVIEW);
    }

    @Test
    void uploadGestureImage_reuploadDeletesPreviousGestureAsset() {
        ListerGestureImage existing = new ListerGestureImage(
                1L, 10L, VerificationGestureType.PEACE_SIGN, "verification/10/old-peace", null);
        when(userRepository.findByFirebaseUid("uid-lister")).thenReturn(Optional.of(lister));
        when(gestureImageRepository.findByUserIdAndGestureType(10L, VerificationGestureType.PEACE_SIGN))
                .thenReturn(Optional.of(existing));
        when(storageService.uploadPrivateImage(eq(10L), any())).thenReturn("verification/10/new-peace");
        when(gestureImageRepository.findByUserId(10L)).thenReturn(List.of(existing));

        MockMultipartFile file = new MockMultipartFile("file", "peace.webp", "image/webp", WEBP_BYTES);
        service.uploadGestureImage(listerAuth, VerificationGestureType.PEACE_SIGN, file);

        assertThat(existing.getPublicId()).isEqualTo("verification/10/new-peace");
        verify(storageService).deletePrivateImage("verification/10/old-peace");
    }

    @Test
    void uploadGovId_rejectsEmptyFile() {
        when(userRepository.findByFirebaseUid("uid-lister")).thenReturn(Optional.of(lister));
        MockMultipartFile empty = new MockMultipartFile("file", "empty.jpg", "image/jpeg", new byte[0]);

        assertThatThrownBy(() -> service.uploadGovId(listerAuth, empty))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(storageService);
    }

    @Test
    void uploadGovId_rejectsOversizedFileOver5MB() {
        when(userRepository.findByFirebaseUid("uid-lister")).thenReturn(Optional.of(lister));
        byte[] oversized = new byte[(int) VerificationService.MAX_FILE_BYTES + 1];
        oversized[0] = (byte) 0xFF;
        oversized[1] = (byte) 0xD8;
        oversized[2] = (byte) 0xFF;
        MockMultipartFile file = new MockMultipartFile("file", "big.jpg", "image/jpeg", oversized);

        assertThatThrownBy(() -> service.uploadGovId(listerAuth, file))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("5 MB");
        verifyNoInteractions(storageService);
    }

    @Test
    void uploadGovId_rejectsSpoofedMimeTypeWithNonImageBytes() {
        when(userRepository.findByFirebaseUid("uid-lister")).thenReturn(Optional.of(lister));
        MockMultipartFile spoofed = new MockMultipartFile(
                "file", "shell.jpg", "image/jpeg", "<?php echo 1; ?>".getBytes());

        assertThatThrownBy(() -> service.uploadGovId(listerAuth, spoofed))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("content");
        verifyNoInteractions(storageService);
    }

    @Test
    void uploadGovId_rejectsMismatchedMimeAndMagicBytes() {
        when(userRepository.findByFirebaseUid("uid-lister")).thenReturn(Optional.of(lister));
        MockMultipartFile mismatched = new MockMultipartFile("file", "wrong.png", "image/png", JPEG_BYTES);

        assertThatThrownBy(() -> service.uploadGovId(listerAuth, mismatched))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(storageService);
    }

    @Test
    void uploadGovId_rejectsSeekerAndBannedAccounts() {
        User seeker = new User(20L, "uid-seeker", "seeker", "s@rommies.com", Role.SEEKER, null, null);
        when(userRepository.findByFirebaseUid("uid-seeker")).thenReturn(Optional.of(seeker));
        MockMultipartFile file = new MockMultipartFile("file", "id.jpg", "image/jpeg", JPEG_BYTES);

        assertThatThrownBy(() -> service.uploadGovId(new AuthenticationDto("s@rommies.com", "uid-seeker"), file))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));

        lister.setAccountStatus(AccountStatus.BANNED_SCAMMER);
        when(userRepository.findByFirebaseUid("uid-lister")).thenReturn(Optional.of(lister));

        assertThatThrownBy(() -> service.uploadGovId(listerAuth, file))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));
        verify(userRepository, never()).save(any());
        verifyNoInteractions(storageService);
    }

    @Test
    void getStatus_returnsVerifiedWhenAdminAlreadyVerified() {
        lister.setVerified(true);
        lister.setGovIdImage("verification/10/id-1");
        when(userRepository.findByFirebaseUid("uid-lister")).thenReturn(Optional.of(lister));
        when(gestureImageRepository.findByUserId(10L)).thenReturn(List.of());

        VerificationStatusDto status = service.getStatus(listerAuth);

        assertThat(status.isVerified()).isTrue();
        assertThat(status.verificationStatus()).isEqualTo(VerificationState.VERIFIED);
    }
}
