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
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class VerificationService {

    public static final long MAX_FILE_BYTES = 5L * 1024 * 1024;
    private static final Set<String> ALLOWED_MIME_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "image/webp"
    );
    private static final List<VerificationGestureType> REQUIRED_GESTURES =
            List.of(VerificationGestureType.values());

    private final UserRepository userRepository;
    private final ListerGestureImageRepository gestureImageRepository;
    private final VerificationStorageService storageService;

    @Transactional
    public VerificationStatusDto uploadGovId(AuthenticationDto authDto, MultipartFile file) {
        User user = resolveActiveLister(authDto);
        byte[] bytes = validateAndReadImage(file);

        String previousPublicId = user.getGovIdImage();
        String newPublicId = storageService.uploadPrivateImage(user.getId(), bytes);

        try {
            user.setGovIdImage(newPublicId);
            // Uploading documents never self-verifies an account; Admin approval belongs to SCRUM-51.
            userRepository.save(user);
        } catch (RuntimeException ex) {
            storageService.deletePrivateImage(newPublicId);
            throw ex;
        }

        scheduleCleanupAfterCommit(previousPublicId);
        return buildStatus(user);
    }

    @Transactional
    public VerificationStatusDto uploadGestureImage(
            AuthenticationDto authDto,
            VerificationGestureType gestureType,
            MultipartFile file) {
        User user = resolveActiveLister(authDto);
        if (gestureType == null) {
            throw new IllegalArgumentException("Gesture type is required.");
        }
        byte[] bytes = validateAndReadImage(file);

        ListerGestureImage entity = gestureImageRepository
                .findByUserIdAndGestureType(user.getId(), gestureType)
                .orElseGet(() -> {
                    ListerGestureImage created = new ListerGestureImage();
                    created.setUserId(user.getId());
                    created.setGestureType(gestureType);
                    return created;
                });

        String previousPublicId = entity.getPublicId();
        String newPublicId = storageService.uploadPrivateImage(user.getId(), bytes);

        try {
            entity.setPublicId(newPublicId);
            entity.setUploadedAt(Instant.now());
            gestureImageRepository.save(entity);
        } catch (RuntimeException ex) {
            storageService.deletePrivateImage(newPublicId);
            throw ex;
        }

        scheduleCleanupAfterCommit(previousPublicId);
        return buildStatus(user);
    }

    @Transactional(readOnly = true)
    public VerificationStatusDto getStatus(AuthenticationDto authDto) {
        User user = resolveActiveLister(authDto);
        return buildStatus(user);
    }

    private User resolveActiveLister(AuthenticationDto authDto) {
        if (authDto == null || authDto.getFirebaseUid() == null || authDto.getFirebaseUid().isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated");
        }
        User user = userRepository.findByFirebaseUid(authDto.getFirebaseUid())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User account not found"));
        if (user.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Account is unavailable.");
        }
        if (user.getRole() != Role.LISTER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only lister accounts can submit verification documents.");
        }
        return user;
    }

    private VerificationStatusDto buildStatus(User user) {
        boolean hasGovId = user.getGovIdImage() != null && !user.getGovIdImage().isBlank();
        List<VerificationGestureType> uploadedGestures = gestureImageRepository.findByUserId(user.getId())
                .stream()
                .map(ListerGestureImage::getGestureType)
                .distinct()
                .toList();

        VerificationState state;
        if (user.isVerified()) {
            state = VerificationState.VERIFIED;
        } else if (hasGovId && uploadedGestures.containsAll(REQUIRED_GESTURES)) {
            state = VerificationState.PENDING_REVIEW;
        } else {
            state = VerificationState.UNSUBMITTED;
        }

        return new VerificationStatusDto(
                user.isVerified(),
                hasGovId,
                uploadedGestures,
                REQUIRED_GESTURES,
                state
        );
    }

    private byte[] validateAndReadImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please select a non-empty image file.");
        }
        if (file.getSize() > MAX_FILE_BYTES) {
            throw new IllegalArgumentException("File exceeds the 5 MB limit.");
        }
        String contentType = normalizeContentType(file.getContentType());
        if (!ALLOWED_MIME_TYPES.contains(contentType)) {
            throw new IllegalArgumentException("Only JPEG, PNG, and WebP images are allowed.");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new IllegalArgumentException("Could not read uploaded file.");
        }

        if (bytes.length == 0) {
            throw new IllegalArgumentException("Please select a non-empty image file.");
        }
        if (bytes.length > MAX_FILE_BYTES) {
            throw new IllegalArgumentException("File exceeds the 5 MB limit.");
        }

        String detectedMime = detectMimeFromMagicBytes(bytes);
        if (detectedMime == null || !detectedMime.equals(contentType)) {
            throw new IllegalArgumentException("File content does not match a valid JPEG, PNG, or WebP image.");
        }
        return bytes;
    }

    private String normalizeContentType(String rawContentType) {
        if (rawContentType == null) {
            return "";
        }
        int semicolon = rawContentType.indexOf(';');
        String base = semicolon >= 0 ? rawContentType.substring(0, semicolon) : rawContentType;
        return base.trim().toLowerCase(Locale.ROOT);
    }

    private String detectMimeFromMagicBytes(byte[] bytes) {
        // JPEG: FF D8 FF
        if (bytes.length >= 3
                && (bytes[0] & 0xFF) == 0xFF
                && (bytes[1] & 0xFF) == 0xD8
                && (bytes[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        // PNG: 89 50 4E 47 0D 0A 1A 0A
        if (bytes.length >= 8
                && (bytes[0] & 0xFF) == 0x89
                && bytes[1] == 0x50
                && bytes[2] == 0x4E
                && bytes[3] == 0x47
                && bytes[4] == 0x0D
                && bytes[5] == 0x0A
                && bytes[6] == 0x1A
                && bytes[7] == 0x0A) {
            return "image/png";
        }
        // WebP: "RIFF" (0..3) + "WEBP" (8..11)
        if (bytes.length >= 12
                && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') {
            return "image/webp";
        }
        return null;
    }

    private void scheduleCleanupAfterCommit(String previousPublicId) {
        if (previousPublicId == null || previousPublicId.isBlank()) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    storageService.deletePrivateImage(previousPublicId);
                }
            });
        } else {
            storageService.deletePrivateImage(previousPublicId);
        }
    }
}
