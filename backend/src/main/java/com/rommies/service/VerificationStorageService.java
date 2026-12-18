package com.rommies.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class VerificationStorageService {

    private static final String RESOURCE_TYPE = "image";
    private static final String DELIVERY_TYPE = "authenticated";
    private static final String VERIFICATION_PREFIX = "verification/";

    private final Cloudinary cloudinary;

    /**
     * Uploads raw verified image bytes to Cloudinary as an authenticated (private) asset
     * isolated under {@code verification/{userId}/<uuid>}. Passes the full path in
     * {@code public_id} (without a separate {@code folder} option) so both Fixed and Dynamic
     * Folder Modes produce the same prefix. Never uses the public {@code rommies_listings}
     * preset and never returns a public {@code secure_url}.
     */
    @SuppressWarnings("unchecked")
    public String uploadPrivateImage(Long userId, byte[] imageBytes) {
        if (userId == null) {
            throw new IllegalArgumentException("User ID is required for verification upload.");
        }
        if (imageBytes == null || imageBytes.length == 0) {
            throw new IllegalArgumentException("Image payload must not be empty.");
        }

        String folder = VERIFICATION_PREFIX + userId;
        String targetPublicId = folder + "/" + UUID.randomUUID();
        Map<String, Object> options = ObjectUtils.asMap(
                "resource_type", RESOURCE_TYPE,
                "type", DELIVERY_TYPE,
                "public_id", targetPublicId,
                "overwrite", false,
                "unique_filename", false
        );

        try {
            Map<String, Object> result = cloudinary.uploader().upload(imageBytes, options);
            Object rawPublicId = result != null ? result.get("public_id") : null;
            if (!(rawPublicId instanceof String publicId)
                    || publicId.isBlank()
                    || !publicId.startsWith(folder + "/")) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Storage provider returned an invalid asset reference.");
            }
            return publicId;
        } catch (IOException ex) {
            log.error("Cloudinary upload failed for verification asset of user {}", userId, ex);
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Failed to upload verification document. Please try again.");
        }
    }

    /**
     * Generates a signed HTTPS delivery URL for a private {@code authenticated} verification asset.
     * Callers must authorize Admin access before returning this URL.
     */
    public String generateSignedPreviewUrl(String publicId) {
        if (publicId == null || publicId.isBlank()
                || !publicId.startsWith(VERIFICATION_PREFIX)
                || publicId.length() <= VERIFICATION_PREFIX.length()
                || publicId.contains("..")) {
            throw new IllegalArgumentException("Invalid verification asset reference.");
        }
        return cloudinary.url()
                .resourceType(RESOURCE_TYPE)
                .type(DELIVERY_TYPE)
                .secure(true)
                .signed(true)
                .generate(publicId);
    }

    /**
     * Best-effort cleanup of a replaced or rolled-back authenticated verification asset.
     * Errors are logged rather than thrown so transient cleanup failures do not fail uploads.
     */
    public void deletePrivateImage(String publicId) {
        if (publicId == null || publicId.isBlank()) {
            return;
        }
        try {
            Map<String, Object> options = ObjectUtils.asMap(
                    "resource_type", RESOURCE_TYPE,
                    "type", DELIVERY_TYPE,
                    "invalidate", true
            );
            cloudinary.uploader().destroy(publicId, options);
        } catch (IOException | RuntimeException ex) {
            log.warn("Failed to delete old verification asset {}: {}", publicId, ex.getMessage());
        }
    }
}
