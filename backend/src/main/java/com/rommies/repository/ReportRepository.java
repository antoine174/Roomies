package com.rommies.repository;

import com.rommies.entity.Report;
import com.rommies.enums.ReportReasonCategory;
import com.rommies.enums.ReportStatus;
import com.rommies.enums.ReportTargetType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface ReportRepository extends JpaRepository<Report, Long> {

    boolean existsByReporterIdAndTargetTypeAndTargetIdAndStatus(
            Long reporterId,
            ReportTargetType targetType,
            Long targetId,
            ReportStatus status
    );

    List<Report> findByTargetTypeAndTargetIdAndStatusAndCreatedAtGreaterThanEqual(
            ReportTargetType targetType,
            Long targetId,
            ReportStatus status,
            Instant createdAt
    );

    List<Report> findByTargetTypeAndTargetIdAndStatus(
            ReportTargetType targetType,
            Long targetId,
            ReportStatus status
    );

    @Query("""
            select count(distinct r.reporterId)
            from Report r
            where r.targetType = :targetType
              and r.targetId = :targetId
              and r.status = :status
              and r.createdAt >= :createdAt
              and r.reasonCategory = :reasonCategory
            """)
    long countDistinctReportersForTargetAndReasonSince(
            @Param("targetType") ReportTargetType targetType,
            @Param("targetId") Long targetId,
            @Param("status") ReportStatus status,
            @Param("createdAt") Instant createdAt,
            @Param("reasonCategory") ReportReasonCategory reasonCategory
    );
}
