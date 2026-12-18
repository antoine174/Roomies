package com.rommies.controller;

import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.CreateReportRequestDto;
import com.rommies.dto.ReportSubmissionResponseDto;
import com.rommies.service.ReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @PostMapping
    public ResponseEntity<ReportSubmissionResponseDto> submitReport(
            @AuthenticationPrincipal AuthenticationDto auth,
            @Valid @RequestBody CreateReportRequestDto request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reportService.submitReport(auth, request));
    }
}
