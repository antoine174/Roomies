package com.rommies.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneOffset;

@Repository
public class ReportRateLimitRepository {

    private static final String CONSUME_REQUEST_SQL = """
            INSERT INTO report_rate_limits (reporter_id, window_started_at, request_count)
            VALUES (?, ?, 1)
            ON CONFLICT (reporter_id) DO UPDATE
            SET window_started_at = CASE
                    WHEN report_rate_limits.window_started_at
                            <= EXCLUDED.window_started_at - INTERVAL '1 hour'
                    THEN EXCLUDED.window_started_at
                    ELSE report_rate_limits.window_started_at
                END,
                request_count = CASE
                    WHEN report_rate_limits.window_started_at
                            <= EXCLUDED.window_started_at - INTERVAL '1 hour'
                    THEN 1
                    ELSE report_rate_limits.request_count + 1
                END
            WHERE report_rate_limits.window_started_at
                    <= EXCLUDED.window_started_at - INTERVAL '1 hour'
                OR report_rate_limits.request_count < 5
            RETURNING request_count
            """;

    private final JdbcTemplate jdbcTemplate;

    public ReportRateLimitRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean tryConsume(Long reporterId) {
        Instant now = Instant.now();
        ResultSetExtractor<Boolean> hasConsumedRequest = resultSet -> resultSet.next();
        return jdbcTemplate.query(
                CONSUME_REQUEST_SQL,
                statement -> {
                    statement.setLong(1, reporterId);
                    statement.setObject(2, now.atOffset(ZoneOffset.UTC));
                },
                hasConsumedRequest
        );
    }
}
