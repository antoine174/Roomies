package com.rommies.service;

import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.CreateReportRequestDto;
import com.rommies.dto.ReportSubmissionResponseDto;
import com.rommies.entity.Comment;
import com.rommies.entity.Listing;
import com.rommies.entity.Report;
import com.rommies.entity.User;
import com.rommies.enums.ReportReasonCategory;
import com.rommies.enums.ReportStatus;
import com.rommies.enums.ReportTargetType;
import com.rommies.repository.CommentRepository;
import com.rommies.repository.ListingRepository;
import com.rommies.repository.ReportRepository;
import com.rommies.repository.ReportRateLimitRepository;
import com.rommies.repository.UserRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ReportService {

    private static final String ACTIVE_REPORT_INDEX = "uq_reports_active_reporter_target";
    private static final int MAX_DETAILS_LENGTH = 2000;

    private final ReportRepository reportRepository;
    private final UserRepository userRepository;
    private final ListingRepository listingRepository;
    private final CommentRepository commentRepository;
    private final ReportRateLimitRepository reportRateLimitRepository;
    private final AlertEvaluationService alertEvaluationService;

    public ReportService(
            ReportRepository reportRepository,
            UserRepository userRepository,
            ListingRepository listingRepository,
            CommentRepository commentRepository,
            ReportRateLimitRepository reportRateLimitRepository,
            AlertEvaluationService alertEvaluationService
    ) {
        this.reportRepository = reportRepository;
        this.userRepository = userRepository;
        this.listingRepository = listingRepository;
        this.commentRepository = commentRepository;
        this.reportRateLimitRepository = reportRateLimitRepository;
        this.alertEvaluationService = alertEvaluationService;
    }

    @Transactional
    public ReportSubmissionResponseDto submitReport(AuthenticationDto auth, CreateReportRequestDto request) {
        if (auth == null || auth.getFirebaseUid() == null || auth.getFirebaseUid().isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated");
        }

        User reporter = userRepository.findByFirebaseUid(auth.getFirebaseUid())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        validateRequest(request);
        Long targetOwnerId = resolveTargetOwnerId(request.targetType(), request.targetId());
        if (reporter.getId().equals(targetOwnerId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You cannot report your own content");
        }

        if (!reportRateLimitRepository.tryConsume(reporter.getId())) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Report submission limit reached");
        }

        if (reportRepository.existsByReporterIdAndTargetTypeAndTargetIdAndStatus(
                reporter.getId(), request.targetType(), request.targetId(), ReportStatus.PENDING)) {
            throw duplicateReportException();
        }

        Report report = new Report();
        report.setReporterId(reporter.getId());
        report.setTargetType(request.targetType());
        report.setTargetId(request.targetId());
        report.setTargetOwnerId(targetOwnerId);
        report.setReasonCategory(request.reasonCategory());
        report.setDetails(request.details());
        report.setStatus(ReportStatus.PENDING);

        Report saved;
        try {
            saved = reportRepository.saveAndFlush(report);
        } catch (DataIntegrityViolationException exception) {
            if (isActiveReportDuplicate(exception)) {
                throw duplicateReportException();
            }
            throw exception;
        }

        alertEvaluationService.evaluateReport(saved);
        return new ReportSubmissionResponseDto(saved.getId(), saved.getCreatedAt());
    }

    private void validateRequest(CreateReportRequestDto request) {
        if (request.reasonCategory() == ReportReasonCategory.OTHER
                && (request.details() == null || request.details().isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Details are required for OTHER reports");
        }
        if (request.details() != null && request.details().length() > MAX_DETAILS_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Details must be at most 2000 characters");
        }
    }

    private Long resolveTargetOwnerId(ReportTargetType targetType, Long targetId) {
        return switch (targetType) {
            case LISTING -> listingRepository.findById(targetId)
                    .map(Listing::getListUserId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));
            case ACCOUNT -> userRepository.findById(targetId)
                    .map(User::getId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found"));
            case COMMENT -> commentRepository.findById(targetId)
                    .map(Comment::getUserId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Comment not found"));
        };
    }

    private boolean isActiveReportDuplicate(DataIntegrityViolationException exception) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof ConstraintViolationException violation
                    && ACTIVE_REPORT_INDEX.equals(violation.getConstraintName())) {
                return true;
            }
        }
        return false;
    }

    private ResponseStatusException duplicateReportException() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "An active report already exists for this target");
    }
}
