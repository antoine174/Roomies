package com.rommies.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.Uploader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VerificationStorageServiceTest {

    @Mock Cloudinary cloudinary;
    @Mock Uploader uploader;

    private VerificationStorageService service;

    @BeforeEach
    void setUp() {
        service = new VerificationStorageService(cloudinary);
    }

    @Test
    @SuppressWarnings("unchecked")
    void uploadPrivateImage_usesAuthenticatedDeliveryAndFullPublicId_andReturnsPublicIdOnly() throws Exception {
        when(cloudinary.uploader()).thenReturn(uploader);
        byte[] bytes = new byte[]{1, 2, 3, 4};

        when(uploader.upload(eq(bytes), anyMap())).thenAnswer(inv -> {
            Map<String, Object> opts = inv.getArgument(1);
            String fullPublicId = (String) opts.get("public_id");
            return Map.of(
                    "public_id", fullPublicId,
                    "secure_url", "https://res.cloudinary.com/demo/image/authenticated/should-not-be-returned"
            );
        });

        String publicId = service.uploadPrivateImage(42L, bytes);

        ArgumentCaptor<Map<String, Object>> optsCaptor = ArgumentCaptor.forClass(Map.class);
        verify(uploader).upload(eq(bytes), optsCaptor.capture());
        Map<String, Object> sent = optsCaptor.getValue();

        assertThat(sent.get("type")).isEqualTo("authenticated");
        assertThat(sent.get("resource_type")).isEqualTo("image");
        assertThat(sent.get("public_id")).isInstanceOf(String.class);
        assertThat((String) sent.get("public_id")).startsWith("verification/42/");
        assertThat(sent.get("overwrite")).isEqualTo(false);
        assertThat(sent.get("unique_filename")).isEqualTo(false);
        assertThat(sent).doesNotContainKey("folder");
        assertThat(sent).doesNotContainKey("upload_preset");
        assertThat(publicId).startsWith("verification/42/");
        assertThat(publicId).doesNotContain("https://");
    }

    @Test
    void uploadPrivateImage_rejectsUnexpectedPublicIdPrefix() throws Exception {
        when(cloudinary.uploader()).thenReturn(uploader);
        when(uploader.upload(any(byte[].class), anyMap()))
                .thenReturn(Map.of("public_id", "listings/99/wrong"));

        assertThatThrownBy(() -> service.uploadPrivateImage(42L, new byte[]{1, 2, 3}))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_GATEWAY));
    }

    @Test
    void uploadPrivateImage_mapsIOExceptionToBadGateway() throws Exception {
        when(cloudinary.uploader()).thenReturn(uploader);
        when(uploader.upload(any(byte[].class), anyMap())).thenThrow(new IOException("timeout"));

        assertThatThrownBy(() -> service.uploadPrivateImage(42L, new byte[]{1, 2, 3}))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_GATEWAY));
    }

    @Test
    void uploadPrivateImage_rejectsEmptyPayloadWithoutCallingCloudinary() {
        assertThatThrownBy(() -> service.uploadPrivateImage(42L, new byte[0]))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(cloudinary);
    }

    @Test
    @SuppressWarnings("unchecked")
    void deletePrivateImage_destroysAuthenticatedAsset() throws Exception {
        when(cloudinary.uploader()).thenReturn(uploader);

        service.deletePrivateImage("verification/42/old-uuid");

        ArgumentCaptor<Map<String, Object>> optsCaptor = ArgumentCaptor.forClass(Map.class);
        verify(uploader).destroy(eq("verification/42/old-uuid"), optsCaptor.capture());
        assertThat(optsCaptor.getValue())
                .containsEntry("resource_type", "image")
                .containsEntry("type", "authenticated")
                .containsEntry("invalidate", true);
    }

    @Test
    void deletePrivateImage_skipsBlankPublicId() {
        service.deletePrivateImage("   ");
        service.deletePrivateImage(null);
        verifyNoInteractions(cloudinary);
    }

    @Test
    void deletePrivateImage_swallowsIOExceptionGracefully() throws Exception {
        when(cloudinary.uploader()).thenReturn(uploader);
        doThrow(new IOException("network blip")).when(uploader).destroy(any(), anyMap());

        assertThatCode(() -> service.deletePrivateImage("verification/42/old-uuid"))
                .doesNotThrowAnyException();
        verify(uploader, never()).upload(any(), anyMap());
    }

    @Test
    void generateSignedPreviewUrl_producesSignedAuthenticatedHttpsUrl() {
        Cloudinary realCloudinary = new Cloudinary("cloudinary://123456:testsecret@demo");
        VerificationStorageService realService = new VerificationStorageService(realCloudinary);

        String url = realService.generateSignedPreviewUrl("verification/42/id-uuid");

        assertThat(url).startsWith("https://res.cloudinary.com/demo/image/authenticated/");
        assertThat(url).contains("/s--");
        assertThat(java.net.URI.create(url).getPath()).endsWith("/verification/42/id-uuid");
    }

    @Test
    void generateSignedPreviewUrl_rejectsBlankNullAndInvalidPrefixes() {
        assertThatThrownBy(() -> service.generateSignedPreviewUrl(null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.generateSignedPreviewUrl("   "))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.generateSignedPreviewUrl("listings/42/public-photo"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.generateSignedPreviewUrl("verification/"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.generateSignedPreviewUrl("verification/../secret/file"))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(cloudinary);
    }
}
