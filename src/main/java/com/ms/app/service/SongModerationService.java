package com.ms.app.service;

import com.ms.app.dto.SongReportDTO;
import com.ms.app.dto.SongReportResolutionDTO;
import com.ms.app.dto.SongReportSubmissionDTO;
import com.ms.app.dto.SongReviewDTO;
import com.ms.app.dto.SongReviewDecisionDTO;
import com.ms.app.model.Song;
import com.ms.app.model.User;
import com.ms.app.repository.SongRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class SongModerationService {
    private static final Set<String> REVIEW_STATUSES = Set.of("PENDING", "ACTIVE", "DECLINED", "ALL");
    private static final Set<String> DECLINE_REASONS = Set.of(
            "COPYRIGHT", "POLICY_VIOLATION", "AUDIO_QUALITY", "METADATA", "DUPLICATE", "OTHER");
    private static final Set<String> REPORT_REASONS = Set.of(
            "COPYRIGHT", "INAPPROPRIATE", "SPAM", "OTHER");
    private static final Set<String> REPORT_STATUSES = Set.of("OPEN", "RESOLVED", "DISMISSED", "ALL");

    private final SongRepository songRepository;
    private final JdbcTemplate jdbcTemplate;
    private final AdminAuditLogService auditLogService;

    public SongModerationService(SongRepository songRepository,
                                 JdbcTemplate jdbcTemplate,
                                 AdminAuditLogService auditLogService) {
        this.songRepository = songRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public Page<SongReviewDTO> listReviews(int page, int size, String status) {
        validatePaging(page, size);
        String normalized = normalizeStatus(status, REVIEW_STATUSES, "review status");
        Pageable pageable = PageRequest.of(page, size);
        Page<Song> songs = "ALL".equals(normalized)
                ? songRepository.findByDeletedAtIsNull(pageable)
                : songRepository.findByStatusAndDeletedAtIsNull(normalized, pageable);
        return songs.map(this::toReviewDTO);
    }

    @Transactional
    public SongReviewDTO approveSong(Long songId, User admin) {
        Song song = findPendingSong(songId);
        song.setStatus("ACTIVE");
        song.setModerationReason(null);
        song.setModerationNote(null);
        song.setModeratedBy(admin);
        song.setModeratedAt(LocalDateTime.now());
        song.setUpdatedAt(LocalDateTime.now());
        Song saved = songRepository.save(song);
        auditLogService.record("SONG_APPROVED", "SONG", saved.getId());
        return toReviewDTO(saved);
    }

    @Transactional
    public SongReviewDTO declineSong(Long songId, SongReviewDecisionDTO decision, User admin) {
        Song song = findPendingSong(songId);
        String reason = normalizeStatus(decision.getReason(), DECLINE_REASONS, "decline reason");
        song.setStatus("DECLINED");
        song.setModerationReason(reason);
        song.setModerationNote(blankToNull(decision.getNote()));
        song.setModeratedBy(admin);
        song.setModeratedAt(LocalDateTime.now());
        song.setUpdatedAt(LocalDateTime.now());
        Song saved = songRepository.save(song);
        auditLogService.record("SONG_DECLINED", "SONG", saved.getId());
        return toReviewDTO(saved);
    }

    @Transactional
    public SongReportDTO reportSong(Long songId, SongReportSubmissionDTO input, User reporter) {
        String reason = normalizeStatus(input.getReason(), REPORT_REASONS, "report reason");
        Song song = songRepository.findByIdForUpdate(songId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Song not found"));
        if (!"ACTIVE".equalsIgnoreCase(song.getStatus()) || !song.isPublic() || song.getDeletedAt() != null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Public song not found");
        }
        if (song.getUser() != null && song.getUser().getId().equals(reporter.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You cannot report your own song");
        }
        Integer duplicate = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM reports
                WHERE reporter_id = ? AND target_type = 'SONG' AND target_id = ? AND status = 'OPEN'
                """, Integer.class, reporter.getId(), songId);
        if (duplicate != null && duplicate > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You already have an open report for this song");
        }
        Long reportId = jdbcTemplate.queryForObject("""
                INSERT INTO reports (reporter_id, target_type, target_id, reason, description, status, created_at)
                VALUES (?, 'SONG', ?, ?, ?, 'OPEN', CURRENT_TIMESTAMP)
                RETURNING id
                """, Long.class, reporter.getId(), songId, reason, blankToNull(input.getDescription()));
        return findReport(reportId);
    }

    @Transactional(readOnly = true)
    public Page<SongReportDTO> listSongReports(int page, int size, String status) {
        validatePaging(page, size);
        String normalized = normalizeStatus(status, REPORT_STATUSES, "report status");
        Pageable pageable = PageRequest.of(page, size);
        String where = " WHERE r.target_type = 'SONG'" + ("ALL".equals(normalized) ? "" : " AND r.status = ?");
        String sql = """
                SELECT r.id, r.target_id AS song_id, s.title AS song_title,
                       COALESCE(u.display_name, u.username, 'Deleted account') AS uploader_name,
                       r.reporter_id,
                       COALESCE(reporter.display_name, reporter.username, 'Deleted account') AS reporter_name,
                       r.reason, r.description, r.status, r.resolution_note, r.created_at
                FROM reports r
                JOIN songs s ON s.id = r.target_id
                LEFT JOIN users u ON u.id = s.uploader_user_id
                LEFT JOIN users reporter ON reporter.id = r.reporter_id
                """ + where + " ORDER BY r.created_at DESC, r.id DESC LIMIT ? OFFSET ?";
        List<SongReportDTO> reports = "ALL".equals(normalized)
                ? jdbcTemplate.query(sql, this::mapReport, size, (long) page * size)
                : jdbcTemplate.query(sql, this::mapReport, normalized, size, (long) page * size);
        Long total = "ALL".equals(normalized)
                ? jdbcTemplate.queryForObject("SELECT COUNT(*) FROM reports r WHERE r.target_type = 'SONG'", Long.class)
                : jdbcTemplate.queryForObject("SELECT COUNT(*) FROM reports r WHERE r.target_type = 'SONG' AND r.status = ?", Long.class, normalized);
        return new PageImpl<>(reports, pageable, total == null ? 0 : total);
    }

    @Transactional
    public SongReportDTO resolveSongReport(Long reportId, SongReportResolutionDTO input, User admin) {
        String status = normalizeStatus(input.getStatus(), Set.of("RESOLVED", "DISMISSED"), "resolution status");
        int updated = jdbcTemplate.update("""
                UPDATE reports
                SET status = ?, resolved_by = ?, resolved_at = CURRENT_TIMESTAMP, resolution_note = ?
                WHERE id = ? AND target_type = 'SONG' AND status = 'OPEN'
                """, status, admin.getId(), blankToNull(input.getNote()), reportId);
        if (updated == 0) {
            Integer exists = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM reports WHERE id = ? AND target_type = 'SONG'",
                    Integer.class, reportId);
            if (exists == null || exists == 0) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Song report not found");
            }
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Song report has already been resolved");
        }
        auditLogService.record("SONG_REPORT_" + status, "SONG_REPORT", reportId);
        return findReport(reportId);
    }

    private Song findPendingSong(Long songId) {
        Song song = songRepository.findByIdForUpdate(songId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Song not found"));
        if (!"PENDING".equalsIgnoreCase(song.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Song has already been reviewed");
        }
        return song;
    }

    private SongReportDTO findReport(Long reportId) {
        return jdbcTemplate.queryForObject("""
                SELECT r.id, r.target_id AS song_id, s.title AS song_title,
                       COALESCE(u.display_name, u.username, 'Deleted account') AS uploader_name,
                       r.reporter_id,
                       COALESCE(reporter.display_name, reporter.username, 'Deleted account') AS reporter_name,
                       r.reason, r.description, r.status, r.resolution_note, r.created_at
                FROM reports r
                JOIN songs s ON s.id = r.target_id
                LEFT JOIN users u ON u.id = s.uploader_user_id
                LEFT JOIN users reporter ON reporter.id = r.reporter_id
                WHERE r.id = ? AND r.target_type = 'SONG'
                """, this::mapReport, reportId);
    }

    private SongReportDTO mapReport(java.sql.ResultSet rs, int rowNum) throws java.sql.SQLException {
        SongReportDTO dto = new SongReportDTO();
        dto.setId(rs.getLong("id"));
        dto.setSongId(rs.getLong("song_id"));
        dto.setSongTitle(rs.getString("song_title"));
        dto.setUploaderName(rs.getString("uploader_name"));
        dto.setReporterId(rs.getLong("reporter_id"));
        dto.setReporterName(rs.getString("reporter_name"));
        dto.setReason(rs.getString("reason"));
        dto.setDescription(rs.getString("description"));
        dto.setStatus(rs.getString("status"));
        dto.setResolutionNote(rs.getString("resolution_note"));
        Timestamp createdAt = rs.getTimestamp("created_at");
        dto.setCreatedAt(createdAt == null ? null : createdAt.toLocalDateTime());
        return dto;
    }

    private SongReviewDTO toReviewDTO(Song song) {
        SongReviewDTO dto = new SongReviewDTO();
        dto.setId(song.getId());
        dto.setTitle(song.getTitle());
        dto.setDescription(song.getDescription());
        dto.setFileUrl(song.getFileUrl());
        dto.setCoverUrl(song.getCoverUrl());
        dto.setDuration(song.getDuration());
        dto.setStatus(song.getStatus());
        dto.setPublic(song.isPublic());
        dto.setModerationReason(song.getModerationReason());
        dto.setModerationNote(song.getModerationNote());
        dto.setCreatedAt(song.getCreatedAt());
        dto.setReleaseDate(song.getReleaseDate());
        dto.setArtistName(song.getArtist() == null ? null : song.getArtist().getName());
        if (song.getUser() != null) {
            dto.setUploaderId(song.getUser().getId());
            dto.setUploaderName(song.getUser().getDisplayname() == null
                    ? song.getUser().getUsername() : song.getUser().getDisplayname());
        }
        return dto;
    }

    private void validatePaging(int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Page must be non-negative and size between 1 and 100");
        }
    }

    private String normalizeStatus(String value, Set<String> allowed, String label) {
        String normalized = value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
        if (!allowed.contains(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown " + label);
        }
        return normalized;
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
