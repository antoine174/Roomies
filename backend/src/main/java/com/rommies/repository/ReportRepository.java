package com.rommies.repository;

import com.rommies.entity.Report;
import com.rommies.enums.ReportStatus;
import com.rommies.enums.ReportTargetType;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportRepository extends JpaRepository<Report, Long> {

    boolean existsByReporterIdAndTargetTypeAndTargetIdAndStatus(
            Long reporterId,
            ReportTargetType targetType,
            Long targetId,
            ReportStatus status
    );
}
