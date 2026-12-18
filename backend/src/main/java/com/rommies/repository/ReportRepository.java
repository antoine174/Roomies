package com.rommies.repository;

import com.rommies.dto.LinkedAlertReportDto;
import com.rommies.entity.Report;
import com.rommies.enums.ReportReasonCategory;
import com.rommies.enums.ReportStatus;
import com.rommies.enums.ReportTargetType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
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

    @Query("""
            select new com.rommies.dto.LinkedAlertReportDto(
                r.id, r.reporterId, u.username, r.reasonCategory, r.details, r.status, r.createdAt)
            from ScamAlert a
            join a.reports r
            join User u on u.id = r.reporterId
            where a.id = :alertId
            order by r.createdAt desc, r.id desc
            """)
    List<LinkedAlertReportDto> findLinkedReportsByAlertId(@Param("alertId") Long alertId);

    @Modifying(flushAutomatically = true)
    @Query(value = """
            update reports
            set status = 'DISMISSED', updated_at = CURRENT_TIMESTAMP
            where id in (select report_id from scam_alert_reports where alert_id = :alertId)
              and status in ('PENDING', 'LINKED_TO_ALERT')
            """, nativeQuery = true)
    int dismissLinkedReports(@Param("alertId") Long alertId);

    @Modifying(flushAutomatically = true)
    @Query(value = """
            update reports
            set status = 'RESOLVED', updated_at = CURRENT_TIMESTAMP
            where id in (select report_id from scam_alert_reports where alert_id = :alertId)
              and status in ('PENDING', 'LINKED_TO_ALERT')
            """, nativeQuery = true)
    int resolveLinkedReports(@Param("alertId") Long alertId);

    @Modifying(flushAutomatically = true)
    @Query(value = """
            update reports
            set status = 'RESOLVED', updated_at = CURRENT_TIMESTAMP
            where id in (select report_id from scam_alert_reports where alert_id in (:alertIds))
              and status in ('PENDING', 'LINKED_TO_ALERT')
            """, nativeQuery = true)
    int resolveLinkedReportsByAlertIds(@Param("alertIds") Collection<Long> alertIds);
}
