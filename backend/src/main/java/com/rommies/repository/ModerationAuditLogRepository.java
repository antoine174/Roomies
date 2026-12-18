package com.rommies.repository;

import com.rommies.entity.ModerationAuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;

import java.util.Optional;
import java.util.Collection;
import java.util.List;

public interface ModerationAuditLogRepository extends Repository<ModerationAuditLog, Long> {

    ModerationAuditLog save(ModerationAuditLog auditLog);

    Optional<ModerationAuditLog> findById(Long id);

    Page<ModerationAuditLog> findAll(Pageable pageable);

    Page<ModerationAuditLog> findByAdminId(Long adminId, Pageable pageable);

    Page<ModerationAuditLog> findByAlertId(Long alertId, Pageable pageable);

    Optional<ModerationAuditLog> findFirstByAlertIdOrderByCreatedAtDesc(Long alertId);

    List<ModerationAuditLog> findByAlertIdInOrderByCreatedAtDesc(Collection<Long> alertIds);
}
