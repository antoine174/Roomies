package com.rommies.repository;

import com.rommies.dto.ScamAlertSeverityCountDto;
import com.rommies.dto.ScamAlertStatusCountDto;
import com.rommies.entity.ScamAlert;
import com.rommies.enums.AlertSeverity;
import com.rommies.enums.ReportTargetType;
import com.rommies.enums.ScamAlertStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ScamAlertRepository extends JpaRepository<ScamAlert, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from ScamAlert a where a.id = :id")
    Optional<ScamAlert> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select a
            from ScamAlert a
            where a.targetOwnerId = :ownerId
              and a.status in :statuses
            order by a.id asc
            """)
    List<ScamAlert> findActiveByTargetOwnerIdForUpdate(
            @Param("ownerId") Long ownerId,
            @Param("statuses") Collection<ScamAlertStatus> statuses
    );

    Optional<ScamAlert> findFirstByTargetTypeAndTargetIdAndStatusIn(
            ReportTargetType targetType,
            Long targetId,
            Collection<ScamAlertStatus> statuses
    );

    @Query(value = """
            select a
            from ScamAlert a
            where (:status is null or a.status = :status)
              and (:severity is null or a.severity = :severity)
              and (:targetType is null or a.targetType = :targetType)
            order by
              case
                when :sortBy = 'severity' and :ascending = true then
                  case a.severity
                    when com.rommies.enums.AlertSeverity.LOW then 0
                    when com.rommies.enums.AlertSeverity.MEDIUM then 1
                    when com.rommies.enums.AlertSeverity.HIGH then 2
                    when com.rommies.enums.AlertSeverity.CRITICAL then 3
                  end
                when :sortBy = 'severity' then
                  case a.severity
                    when com.rommies.enums.AlertSeverity.CRITICAL then 0
                    when com.rommies.enums.AlertSeverity.HIGH then 1
                    when com.rommies.enums.AlertSeverity.MEDIUM then 2
                    when com.rommies.enums.AlertSeverity.LOW then 3
                  end
                else 0
              end,
              case when :sortBy = 'recency' and :ascending = true then a.createdAt else null end asc,
              case when :sortBy = 'recency' and :ascending = false then a.createdAt else null end desc,
              a.id desc
            """,
            countQuery = """
                    select count(a)
                    from ScamAlert a
                    where (:status is null or a.status = :status)
                      and (:severity is null or a.severity = :severity)
                      and (:targetType is null or a.targetType = :targetType)
                    """)
    Page<ScamAlert> searchAlerts(
            @Param("status") ScamAlertStatus status,
            @Param("severity") AlertSeverity severity,
            @Param("targetType") ReportTargetType targetType,
            @Param("sortBy") String sortBy,
            @Param("ascending") boolean ascending,
            Pageable pageable
    );

    @Query("""
            select new com.rommies.dto.ScamAlertStatusCountDto(a.status, count(a))
            from ScamAlert a
            group by a.status
            """)
    List<ScamAlertStatusCountDto> countAlertsByStatus();

    @Query("""
            select new com.rommies.dto.ScamAlertSeverityCountDto(a.severity, count(a))
            from ScamAlert a
            group by a.severity
            """)
    List<ScamAlertSeverityCountDto> countAlertsBySeverity();

    @Query("""
            select count(distinct r.reporterId)
            from ScamAlert a
            join a.reports r
            where a.id = :alertId
            """)
    long countDistinctReportersByAlertId(@Param("alertId") Long alertId);

    long countByTargetOwnerIdAndIdNot(Long targetOwnerId, Long alertId);
}
