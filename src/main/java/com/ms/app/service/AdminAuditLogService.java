package com.ms.app.service;

import com.ms.app.dto.AdminAuditLogDTO;
import com.ms.app.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.sql.Timestamp;
import java.util.List;

@Service
public class AdminAuditLogService {
    private final JdbcTemplate jdbcTemplate;

    public AdminAuditLogService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public void record(String action, String targetType, Long targetId) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Object principal = authentication == null ? null : authentication.getPrincipal();
        Long actorId = principal instanceof User user ? user.getId() : null;
        jdbcTemplate.update("""
                INSERT INTO audit_logs (actor_id, action, target_type, target_id, created_at)
                VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP)
                """, actorId, action, targetType, targetId);
    }

    @Transactional(readOnly = true)
    public Page<AdminAuditLogDTO> list(int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Page must be non-negative and size between 1 and 100");
        }
        Pageable pageable = PageRequest.of(page, size);
        List<AdminAuditLogDTO> content = jdbcTemplate.query("""
                SELECT log.id, log.actor_id,
                       COALESCE(u.display_name, u.username, 'Deleted account') AS actor_name,
                       log.action, log.target_type, log.target_id, log.created_at
                FROM audit_logs log
                LEFT JOIN users u ON u.id = log.actor_id
                ORDER BY log.created_at DESC, log.id DESC
                LIMIT ? OFFSET ?
                """,
                (rs, rowNum) -> {
                    AdminAuditLogDTO item = new AdminAuditLogDTO();
                    item.setId(rs.getLong("id"));
                    item.setActorId(rs.getObject("actor_id", Long.class));
                    item.setActorName(rs.getString("actor_name"));
                    item.setAction(rs.getString("action"));
                    item.setTargetType(rs.getString("target_type"));
                    item.setTargetId(rs.getObject("target_id", Long.class));
                    Timestamp createdAt = rs.getTimestamp("created_at");
                    item.setCreatedAt(createdAt == null ? null : createdAt.toLocalDateTime());
                    return item;
                }, size, (long) page * size);
        Long total = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM audit_logs", Long.class);
        return new PageImpl<>(content, pageable, total == null ? 0 : total);
    }
}
