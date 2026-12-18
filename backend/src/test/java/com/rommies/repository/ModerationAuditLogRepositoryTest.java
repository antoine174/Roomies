package com.rommies.repository;

import com.rommies.entity.ModerationAuditLog;
import com.rommies.entity.User;
import com.rommies.enums.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
class ModerationAuditLogRepositoryTest {

    @Autowired
    private ModerationAuditLogRepository moderationAuditLogRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void persistsAuditMetadataAndPreventsUpdates() {
        User admin = createAdmin();
        ModerationAuditLog saved = moderationAuditLogRepository.save(new ModerationAuditLog(
                admin.getId(),
                "ALERT_REJECTED",
                "LISTING",
                123L,
                null,
                "FALSE_POSITIVE",
                Map.of("comment", "No violation found")
        ));
        ModerationAuditLog persisted = moderationAuditLogRepository.findById(saved.getId()).orElseThrow();

        assertNotNull(persisted.getCreatedAt());
        assertEquals("ALERT_REJECTED", persisted.getActionType());
        assertEquals("No violation found", persisted.getMetadataJson().get("comment"));
        assertThrows(DataAccessException.class, () ->
                jdbcTemplate.update(
                        "update moderation_audit_logs set reason = ? where id = ?",
                        "edited reason",
                        saved.getId()));
    }

    @Test
    void preventsAuditLogDeletion() {
        User admin = createAdmin();
        ModerationAuditLog saved = moderationAuditLogRepository.save(new ModerationAuditLog(
                admin.getId(),
                "ALERT_REJECTED",
                "ACCOUNT",
                123L,
                null,
                "NO_VIOLATION",
                null
        ));

        assertThrows(DataAccessException.class, () ->
                jdbcTemplate.update("delete from moderation_audit_logs where id = ?", saved.getId()));
    }

    private User createAdmin() {
        String unique = UUID.randomUUID().toString();
        User admin = new User();
        admin.setFirebaseUid("audit-test-" + unique);
        admin.setUsername("audit-test-" + unique);
        admin.setEmail(unique + "@example.com");
        admin.setRole(Role.ADMIN);
        return userRepository.saveAndFlush(admin);
    }
}
