package com.rommies.controller;

import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.VerificationStatusDto;
import com.rommies.enums.VerificationGestureType;
import com.rommies.service.VerificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/verification")
@RequiredArgsConstructor
public class VerificationController {

    private final VerificationService verificationService;

    @PostMapping(value = "/gov-id", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<VerificationStatusDto> uploadGovId(
            @AuthenticationPrincipal AuthenticationDto authDto,
            @RequestPart("file") MultipartFile file) {
        return ResponseEntity.ok(verificationService.uploadGovId(authDto, file));
    }

    @PostMapping(value = "/gestures", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<VerificationStatusDto> uploadGestureImage(
            @AuthenticationPrincipal AuthenticationDto authDto,
            @RequestParam("gestureType") VerificationGestureType gestureType,
            @RequestPart("file") MultipartFile file) {
        return ResponseEntity.ok(verificationService.uploadGestureImage(authDto, gestureType, file));
    }

    @GetMapping("/status")
    public ResponseEntity<VerificationStatusDto> getStatus(
            @AuthenticationPrincipal AuthenticationDto authDto) {
        return ResponseEntity.ok(verificationService.getStatus(authDto));
    }
}
