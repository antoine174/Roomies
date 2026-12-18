package com.rommies.service;

import com.rommies.dto.AdminVerificationDetailDto;
import com.rommies.dto.AdminVerificationDetailDto.GesturePreviewDto;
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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminVerificationService {

    private static final List<VerificationGestureType> REQUIRED_GESTURES =
            List.of(VerificationGestureType.values());

    private final UserRepository userRepository;
    private final ListerGestureImageRepository gestureImageRepository;
    private final VerificationStorageService storageService;

    @Transactional(readOnly = true)
    public List<AdminVerificationSummaryDto> getPendingVerifications(AuthenticationDto authDto) {
        resolveActiveAdmin(authDto);

        List<User> candidates = userRepository.findUnverifiedWithGovId(Role.LISTER, AccountStatus.ACTIVE);
        if (candidates.isEmpty()) {
            return List.of();
        }

        List<Long> userIds = candidates.stream().map(User::getId).toList();
        Map<Long, List<ListerGestureImage>> gesturesByUser = gestureImageRepository.findByUserIdIn(userIds)
                .stream()
                .collect(Collectors.groupingBy(ListerGestureImage::getUserId));

        List<AdminVerificationSummaryDto> pending = new ArrayList<>();
        for (User candidate : candidates) {
            if (!hasGovId(candidate)) {
                continue;
            }
            List<ListerGestureImage> gestures = gesturesByUser.getOrDefault(candidate.getId(), List.of());
            List<VerificationGestureType> uploadedTypes = extractSortedGestureTypes(gestures);
            if (!uploadedTypes.containsAll(REQUIRED_GESTURES)) {
                continue;
            }

            Instant submittedAt = gestures.stream()
                    .map(ListerGestureImage::getUploadedAt)
                    .filter(Objects::nonNull)
                    .max(Comparator.naturalOrder())
                    .orElse(null);

            pending.add(new AdminVerificationSummaryDto(
                    candidate.getId(),
                    candidate.getUsername(),
                    candidate.getEmail(),
                    true,
                    uploadedTypes,
                    REQUIRED_GESTURES,
                    submittedAt,
                    VerificationState.PENDING_REVIEW
            ));
        }

        pending.sort(Comparator
                .comparing(AdminVerificationSummaryDto::submittedAt, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(AdminVerificationSummaryDto::userId));
        return pending;
    }

    @Transactional(readOnly = true)
    public AdminVerificationDetailDto getVerificationDetail(AuthenticationDto authDto, Long userId) {
        resolveActiveAdmin(authDto);
        User target = resolveLister(userId);
        List<ListerGestureImage> gestures = gestureImageRepository.findByUserId(target.getId());
        return buildDetailDto(target, gestures);
    }

    @Transactional
    public AdminVerificationDetailDto approveLister(AuthenticationDto authDto, Long userId) {
        User admin = resolveActiveAdmin(authDto);
        User target = resolveActiveLister(userId);
        List<ListerGestureImage> gestures = gestureImageRepository.findByUserId(target.getId());
        List<VerificationGestureType> uploadedTypes = extractSortedGestureTypes(gestures);

        if (!hasGovId(target) || !uploadedTypes.containsAll(REQUIRED_GESTURES)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Lister verification submission is incomplete. Government ID and all required selfie gestures must be uploaded before approval.");
        }

        target.setVerified(true);
        userRepository.save(target);
        log.info("Admin {} approved identity verification for lister {}", admin.getId(), target.getId());
        return buildDetailDto(target, gestures);
    }

    @Transactional
    public AdminVerificationDetailDto rejectLister(AuthenticationDto authDto, Long userId, String reason) {
        User admin = resolveActiveAdmin(authDto);
        User target = resolveActiveLister(userId);
        List<ListerGestureImage> gestures = gestureImageRepository.findByUserId(target.getId());

        List<String> publicIdsToDelete = new ArrayList<>();
        if (hasGovId(target)) {
            publicIdsToDelete.add(target.getGovIdImage());
        }
        for (ListerGestureImage gesture : gestures) {
            if (gesture.getPublicId() != null && !gesture.getPublicId().isBlank()) {
                publicIdsToDelete.add(gesture.getPublicId());
            }
        }

        target.setVerified(false);
        target.setGovIdImage(null);
        userRepository.save(target);
        gestureImageRepository.deleteByUserId(target.getId());

        String normalizedReason = reason != null ? reason.trim() : "";
        if (normalizedReason.isEmpty()) {
            log.info("Admin {} rejected identity verification for lister {} and reset documents",
                    admin.getId(), target.getId());
        } else {
            log.info("Admin {} rejected identity verification for lister {} (reason={}) and reset documents",
                    admin.getId(), target.getId(), normalizedReason);
        }

        scheduleCleanupAfterCommit(publicIdsToDelete);
        return new AdminVerificationDetailDto(
                target.getId(),
                target.getUsername(),
                target.getEmail(),
                false,
                VerificationState.UNSUBMITTED,
                null,
                List.of()
        );
    }

    private User resolveActiveAdmin(AuthenticationDto authDto) {
        if (authDto == null || authDto.getFirebaseUid() == null || authDto.getFirebaseUid().isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated");
        }
        User admin = userRepository.findByFirebaseUid(authDto.getFirebaseUid())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User account not found"));
        if (admin.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Account is unavailable.");
        }
        if (admin.getRole() != Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin access is required.");
        }
        return admin;
    }

    private User resolveLister(Long userId) {
        User target = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lister not found."));
        if (target.getRole() != Role.LISTER) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Lister not found.");
        }
        return target;
    }

    private User resolveActiveLister(Long userId) {
        User target = resolveLister(userId);
        if (target.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Lister account is not active.");
        }
        return target;
    }

    private AdminVerificationDetailDto buildDetailDto(User user, List<ListerGestureImage> gestures) {
        boolean hasGovId = hasGovId(user);
        List<VerificationGestureType> uploadedTypes = extractSortedGestureTypes(gestures);
        VerificationState state = resolveState(user.isVerified(), hasGovId, uploadedTypes);

        String govIdUrl = hasGovId ? storageService.generateSignedPreviewUrl(user.getGovIdImage()) : null;
        List<GesturePreviewDto> gesturePreviews = gestures.stream()
                .sorted(Comparator.comparingInt(g -> g.getGestureType().ordinal()))
                .map(gesture -> new GesturePreviewDto(
                        gesture.getGestureType(),
                        storageService.generateSignedPreviewUrl(gesture.getPublicId()),
                        gesture.getUploadedAt()
                ))
                .toList();

        return new AdminVerificationDetailDto(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.isVerified(),
                state,
                govIdUrl,
                gesturePreviews
        );
    }

    private boolean hasGovId(User user) {
        return user.getGovIdImage() != null && !user.getGovIdImage().isBlank();
    }

    private List<VerificationGestureType> extractSortedGestureTypes(List<ListerGestureImage> gestures) {
        return gestures.stream()
                .map(ListerGestureImage::getGestureType)
                .filter(Objects::nonNull)
                .distinct()
                .sorted(Comparator.comparingInt(Enum::ordinal))
                .toList();
    }

    private VerificationState resolveState(
            boolean isVerified,
            boolean hasGovId,
            List<VerificationGestureType> uploadedTypes) {
        if (isVerified) {
            return VerificationState.VERIFIED;
        }
        if (hasGovId && uploadedTypes.containsAll(REQUIRED_GESTURES)) {
            return VerificationState.PENDING_REVIEW;
        }
        return VerificationState.UNSUBMITTED;
    }

    private void scheduleCleanupAfterCommit(List<String> publicIds) {
        if (publicIds == null || publicIds.isEmpty()) {
            return;
        }
        List<String> snapshot = List.copyOf(publicIds);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    for (String publicId : snapshot) {
                        storageService.deletePrivateImage(publicId);
                    }
                }
            });
        } else {
            for (String publicId : snapshot) {
                storageService.deletePrivateImage(publicId);
            }
        }
    }
}
