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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReportServiceTest {

    private ReportRepository reportRepository;
    private UserRepository userRepository;
    private ListingRepository listingRepository;
    private CommentRepository commentRepository;
    private ReportRateLimitRepository reportRateLimitRepository;
    private AlertEvaluationService alertEvaluationService;
    private ReportService reportService;
    private final AuthenticationDto auth = new AuthenticationDto("reporter@example.com", "reporter-uid");
    private final User reporter = new User(1L, "reporter-uid", "reporter", "reporter@example.com", null, null, null);

    @BeforeEach
    void setUp() {
        reportRepository = mock(ReportRepository.class);
        userRepository = mock(UserRepository.class);
        listingRepository = mock(ListingRepository.class);
        commentRepository = mock(CommentRepository.class);
        reportRateLimitRepository = mock(ReportRateLimitRepository.class);
        alertEvaluationService = mock(AlertEvaluationService.class);
        reportService = new ReportService(
                reportRepository, userRepository, listingRepository, commentRepository,
                reportRateLimitRepository, alertEvaluationService);

        when(userRepository.findByFirebaseUid("reporter-uid")).thenReturn(Optional.of(reporter));
        when(reportRateLimitRepository.tryConsume(1L)).thenReturn(true);
        when(reportRepository.existsByReporterIdAndTargetTypeAndTargetIdAndStatus(
                any(), any(), any(), any())).thenReturn(false);
    }

    @Test
    void submitReportResolvesListingOwnerAndPersistsReport() {
        Listing listing = new Listing();
        listing.setListUserId(2L);
        when(listingRepository.findById(8L)).thenReturn(Optional.of(listing));
        Instant createdAt = Instant.parse("2026-12-17T20:00:00Z");
        when(reportRepository.saveAndFlush(any(Report.class))).thenAnswer(invocation -> {
            Report report = invocation.getArgument(0);
            report.setId(12L);
            report.setCreatedAt(createdAt);
            return report;
        });

        ReportSubmissionResponseDto response = reportService.submitReport(auth, new CreateReportRequestDto(
                ReportTargetType.LISTING, 8L, ReportReasonCategory.SPAM, "Repeated spam"
        ));

        assertEquals(12L, response.reportId());
        assertEquals(createdAt, response.createdAt());
        verify(reportRepository).saveAndFlush(argThat(report ->
                report.getReporterId().equals(1L)
                        && report.getTargetOwnerId().equals(2L)
                        && report.getTargetType() == ReportTargetType.LISTING
                        && report.getTargetId().equals(8L)
                        && report.getStatus() == ReportStatus.PENDING));
        verify(alertEvaluationService).evaluateReport(any(Report.class));
    }

    @Test
    void submitReportResolvesCommentAuthor() {
        Comment comment = new Comment();
        comment.setUserId(3L);
        when(commentRepository.findById(4L)).thenReturn(Optional.of(comment));
        when(reportRepository.saveAndFlush(any(Report.class))).thenAnswer(invocation -> {
            Report report = invocation.getArgument(0);
            report.setId(13L);
            report.setCreatedAt(Instant.now());
            return report;
        });

        reportService.submitReport(auth, new CreateReportRequestDto(
                ReportTargetType.COMMENT, 4L, ReportReasonCategory.HARASSMENT, null
        ));

        verify(reportRepository).saveAndFlush(argThat(report -> report.getTargetOwnerId().equals(3L)));
    }

    @Test
    void submitReportRejectsOtherWithoutNonblankDetails() {
        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () ->
                reportService.submitReport(auth, new CreateReportRequestDto(
                        ReportTargetType.LISTING, 8L, ReportReasonCategory.OTHER, "  "
                )));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(listingRepository, never()).findById(any());
        verify(reportRepository, never()).saveAndFlush(any());
    }

    @Test
    void submitReportReturnsNotFoundForMissingTarget() {
        when(listingRepository.findById(8L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () ->
                reportService.submitReport(auth, new CreateReportRequestDto(
                        ReportTargetType.LISTING, 8L, ReportReasonCategory.SPAM, null
                )));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(reportRepository, never()).saveAndFlush(any());
    }

    @Test
    void submitReportReturnsConflictForExistingPendingReport() {
        Listing listing = new Listing();
        listing.setListUserId(2L);
        when(listingRepository.findById(8L)).thenReturn(Optional.of(listing));
        when(reportRepository.existsByReporterIdAndTargetTypeAndTargetIdAndStatus(
                1L, ReportTargetType.LISTING, 8L, ReportStatus.PENDING)).thenReturn(true);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () ->
                reportService.submitReport(auth, new CreateReportRequestDto(
                        ReportTargetType.LISTING, 8L, ReportReasonCategory.SPAM, null
                )));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(reportRepository, never()).saveAndFlush(any());
    }

    @Test
    void submitReportReturnsTooManyRequestsWhenRateLimitIsExceeded() {
        Listing listing = new Listing();
        listing.setListUserId(2L);
        when(listingRepository.findById(8L)).thenReturn(Optional.of(listing));
        when(reportRateLimitRepository.tryConsume(1L)).thenReturn(false);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () ->
                reportService.submitReport(auth, new CreateReportRequestDto(
                        ReportTargetType.LISTING, 8L, ReportReasonCategory.SPAM, null
                )));

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, exception.getStatusCode());
        verify(reportRepository, never()).existsByReporterIdAndTargetTypeAndTargetIdAndStatus(
                any(), any(), any(), any());
        verify(reportRepository, never()).saveAndFlush(any());
    }

    @Test
    void submitReportRejectsReportingOwnAccount() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(reporter));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () ->
                reportService.submitReport(auth, new CreateReportRequestDto(
                        ReportTargetType.ACCOUNT, 1L, ReportReasonCategory.SPAM, null
                )));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(reportRepository, never()).saveAndFlush(any());
    }
}
