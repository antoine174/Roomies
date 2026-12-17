package com.rommies.repository;

import com.rommies.entity.User;
import com.rommies.enums.Role;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class ReportRateLimitRepositoryTest {

    @Autowired
    private ReportRateLimitRepository reportRateLimitRepository;

    @Autowired
    private UserRepository userRepository;

    private Long reporterId;

    @BeforeEach
    void createReporter() {
        User reporter = new User();
        reporter.setFirebaseUid("rate-limit-test-" + System.nanoTime());
        reporter.setUsername("rate-limit-test-" + System.nanoTime());
        reporter.setEmail("rate-limit-test-" + System.nanoTime() + "@example.com");
        reporter.setRole(Role.SEEKER);
        reporterId = userRepository.saveAndFlush(reporter).getId();
    }

    @AfterEach
    void deleteReporter() {
        if (reporterId != null) {
            userRepository.deleteById(reporterId);
        }
    }

    @Test
    void allowsFiveRequestsThenRejectsFurtherRequestsWithinTheHour() {
        for (int attempt = 0; attempt < 5; attempt++) {
            assertTrue(reportRateLimitRepository.tryConsume(reporterId));
        }

        assertFalse(reportRateLimitRepository.tryConsume(reporterId));
    }
}
