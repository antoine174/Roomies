package com.rommies.controller;

import com.rommies.config.SecurityConfig;
import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.VerificationStatusDto;
import com.rommies.dto.VerificationStatusDto.VerificationState;
import com.rommies.enums.VerificationGestureType;
import com.rommies.exception.GlobalExceptionHandler;
import com.rommies.middleware.FirebaseAuthFilter;
import com.rommies.middleware.FirebaseIdentityProvider;
import com.rommies.repository.UserRepository;
import com.rommies.service.VerificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(VerificationController.class)
@Import({SecurityConfig.class, FirebaseAuthFilter.class, GlobalExceptionHandler.class})
class VerificationControllerTest {

    private static final byte[] JPEG_BYTES = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 1, 2};

    @Autowired MockMvc mockMvc;
    @MockitoBean VerificationService verificationService;
    @MockitoBean UserRepository userRepository;
    @MockitoBean FirebaseIdentityProvider firebaseIdentityProvider;

    private static Authentication authFor(String uid, String email, String authority) {
        return new UsernamePasswordAuthenticationToken(
                new AuthenticationDto(email, uid),
                null,
                List.of(new SimpleGrantedAuthority(authority)));
    }

    @Test
    void uploadGovId_returns200_whenLister() throws Exception {
        VerificationStatusDto response = new VerificationStatusDto(
                false, true, List.of(), List.of(VerificationGestureType.values()), VerificationState.UNSUBMITTED);
        when(verificationService.uploadGovId(any(), any())).thenReturn(response);

        MockMultipartFile file = new MockMultipartFile("file", "id.jpg", "image/jpeg", JPEG_BYTES);

        mockMvc.perform(multipart("/verification/gov-id")
                        .file(file)
                        .with(authentication(authFor("uid-lister", "host@rommies.com", "LISTER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isVerified").value(false))
                .andExpect(jsonPath("$.hasGovId").value(true))
                .andExpect(jsonPath("$.verificationStatus").value("UNSUBMITTED"))
                .andExpect(jsonPath("$.govIdImage").doesNotExist())
                .andExpect(jsonPath("$.publicId").doesNotExist());

        verify(verificationService).uploadGovId(any(), any());
    }

    @Test
    void uploadGesture_returns200_whenListerUploadsValidGesture() throws Exception {
        VerificationStatusDto response = new VerificationStatusDto(
                false,
                true,
                List.of(VerificationGestureType.PEACE_SIGN, VerificationGestureType.THUMBS_UP),
                List.of(VerificationGestureType.values()),
                VerificationState.PENDING_REVIEW);
        when(verificationService.uploadGestureImage(any(), eq(VerificationGestureType.PEACE_SIGN), any()))
                .thenReturn(response);

        MockMultipartFile file = new MockMultipartFile("file", "peace.jpg", "image/jpeg", JPEG_BYTES);

        mockMvc.perform(multipart("/verification/gestures")
                        .file(file)
                        .param("gestureType", "PEACE_SIGN")
                        .with(authentication(authFor("uid-lister", "host@rommies.com", "LISTER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isVerified").value(false))
                .andExpect(jsonPath("$.verificationStatus").value("PENDING_REVIEW"));
    }

    @Test
    void uploadGesture_returns400_whenGestureTypeIsInvalid() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "wave.jpg", "image/jpeg", JPEG_BYTES);

        mockMvc.perform(multipart("/verification/gestures")
                        .file(file)
                        .param("gestureType", "WAVE_HAND")
                        .with(authentication(authFor("uid-lister", "host@rommies.com", "LISTER"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"));

        verifyNoInteractions(verificationService);
    }

    @Test
    void uploadGovId_returns400_whenFilePartMissing() throws Exception {
        mockMvc.perform(multipart("/verification/gov-id")
                        .with(authentication(authFor("uid-lister", "host@rommies.com", "LISTER"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MISSING_FILE"));

        verifyNoInteractions(verificationService);
    }

    @Test
    void uploadGovId_returns400_whenServiceRejectsFile() throws Exception {
        when(verificationService.uploadGovId(any(), any()))
                .thenThrow(new IllegalArgumentException("File exceeds the 5 MB limit."));

        MockMultipartFile file = new MockMultipartFile("file", "big.jpg", "image/jpeg", JPEG_BYTES);

        mockMvc.perform(multipart("/verification/gov-id")
                        .file(file)
                        .with(authentication(authFor("uid-lister", "host@rommies.com", "LISTER"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_VERIFICATION_FILE"));
    }

    @Test
    void getStatus_returns200_whenLister() throws Exception {
        VerificationStatusDto response = new VerificationStatusDto(
                false, false, List.of(), List.of(VerificationGestureType.values()), VerificationState.UNSUBMITTED);
        when(verificationService.getStatus(any())).thenReturn(response);

        mockMvc.perform(get("/verification/status")
                        .with(authentication(authFor("uid-lister", "host@rommies.com", "LISTER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isVerified").value(false))
                .andExpect(jsonPath("$.hasGovId").value(false))
                .andExpect(jsonPath("$.requiredGestures.length()").value(2));
    }

    @Test
    void endpoints_return403_whenSeeker() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "id.jpg", "image/jpeg", JPEG_BYTES);

        mockMvc.perform(multipart("/verification/gov-id")
                        .file(file)
                        .with(authentication(authFor("uid-seeker", "seeker@rommies.com", "SEEKER"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/verification/status")
                        .with(authentication(authFor("uid-seeker", "seeker@rommies.com", "SEEKER"))))
                .andExpect(status().isForbidden());

        verifyNoInteractions(verificationService);
    }

    @Test
    void endpoints_return401_whenUnauthenticated() throws Exception {
        mockMvc.perform(get("/verification/status"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(verificationService);
    }
}
