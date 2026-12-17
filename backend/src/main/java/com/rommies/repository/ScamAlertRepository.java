package com.rommies.repository;

import com.rommies.entity.ScamAlert;
import com.rommies.enums.ReportTargetType;
import com.rommies.enums.ScamAlertStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.Optional;

public interface ScamAlertRepository extends JpaRepository<ScamAlert, Long> {

    Optional<ScamAlert> findFirstByTargetTypeAndTargetIdAndStatusIn(
            ReportTargetType targetType,
            Long targetId,
            Collection<ScamAlertStatus> statuses
    );
}
