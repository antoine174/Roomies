package com.rommies.repository;

import com.rommies.entity.ModerationAuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;

import java.util.Optional;

public interface ModerationAuditLogRepository extends Repository<ModerationAuditLog, Long> {

    ModerationAuditLog save(ModerationAuditLog auditLog);

    Optional<ModerationAuditLog> findById(Long id);

    Page<ModerationAuditLog> findAll(Pageable pageable);

    Page<ModerationAuditLog> findByAdminId(Long adminId, Pageable pageable);

    Page<ModerationAuditLog> findByAlertId(Long alertId, Pageable pageable);
}
