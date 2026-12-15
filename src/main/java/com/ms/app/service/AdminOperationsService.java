package com.ms.app.service;

import com.ms.app.dto.AdminBannerRequestDTO;
import com.ms.app.dto.AdminDashboardDTO;
import com.ms.app.dto.NotificationBroadcastDTO;
import com.ms.app.dto.SiteLanguageDTO;
import com.ms.app.dto.ThemeColorDTO;
import com.ms.app.dto.ThemeProfileDTO;
import com.ms.app.model.AdminBanner;
import com.ms.app.model.NotificationCampaign;
import com.ms.app.model.SiteLanguage;
import com.ms.app.model.ThemeColor;
import com.ms.app.model.ThemeProfile;
import com.ms.app.model.User;
import com.ms.app.repository.AdminBannerRepository;
import com.ms.app.repository.NotificationCampaignRepository;
import com.ms.app.repository.SiteLanguageRepository;
import com.ms.app.repository.ThemeColorRepository;
import com.ms.app.repository.ThemeProfileRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class AdminOperationsService {
    private static final Set<String> BANNER_STATUSES = Set.of("DRAFT", "LIVE", "PAUSED");
    private static final Set<String> BANNER_IMAGE_FITS = Set.of("cover", "contain");
    private static final Set<String> BANNER_IMAGE_POSITIONS = Set.of("center", "top", "bottom", "left", "right");
    private static final Set<String> AUDIENCES = Set.of("ALL", "LISTENERS", "ARTISTS", "ADMINS");
    private static final Set<Integer> ANALYTICS_RANGES = Set.of(7, 30, 90);

    private final AdminBannerRepository bannerRepository;
    private final SiteLanguageRepository languageRepository;
    private final ThemeColorRepository themeColorRepository;
    private final ThemeProfileRepository themeProfileRepository;
    private final NotificationCampaignRepository campaignRepository;
    private final JdbcTemplate jdbcTemplate;
    private final AdminAuditLogService auditLogService;

    public AdminOperationsService(AdminBannerRepository bannerRepository,
                                  SiteLanguageRepository languageRepository,
                                  ThemeColorRepository themeColorRepository,
                                  ThemeProfileRepository themeProfileRepository,
                                  NotificationCampaignRepository campaignRepository,
                                  JdbcTemplate jdbcTemplate,
                                  AdminAuditLogService auditLogService) {
        this.bannerRepository = bannerRepository;
        this.languageRepository = languageRepository;
        this.themeColorRepository = themeColorRepository;
        this.themeProfileRepository = themeProfileRepository;
        this.campaignRepository = campaignRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public Page<AdminBanner> listBanners(Pageable pageable) {
        return bannerRepository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Page<AdminBanner> listActiveBanners(Pageable pageable) {
        return bannerRepository.findByStatusOrderByCreatedAtDesc("LIVE", pageable);
    }

    @Transactional
    public AdminBanner createBanner(AdminBannerRequestDTO input) {
        AdminBanner banner = new AdminBanner();
        applyBannerInput(banner, input);
        banner.setStatus("DRAFT");
        banner.setCreatedAt(LocalDateTime.now());
        banner.setUpdatedAt(LocalDateTime.now());
        AdminBanner saved = bannerRepository.save(banner);
        auditLogService.record("BANNER_CREATED", "BANNER", saved.getId());
        return saved;
    }

    @Transactional
    public AdminBanner updateBanner(Long id, AdminBannerRequestDTO input) {
        AdminBanner banner = bannerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Banner not found"));
        applyBannerInput(banner, input);
        banner.setUpdatedAt(LocalDateTime.now());
        AdminBanner saved = bannerRepository.save(banner);
        auditLogService.record("BANNER_UPDATED", "BANNER", saved.getId());
        return saved;
    }

    @Transactional
    public AdminBanner updateBannerStatus(Long id, String status) {
        String normalized = status == null ? "" : status.trim().toUpperCase(Locale.ROOT);
        if (!BANNER_STATUSES.contains(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status must be DRAFT, LIVE or PAUSED");
        }
        AdminBanner banner = bannerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Banner not found"));
        banner.setStatus(normalized);
        banner.setUpdatedAt(LocalDateTime.now());
        AdminBanner saved = bannerRepository.save(banner);
        auditLogService.record("BANNER_STATUS_CHANGED", "BANNER", saved.getId());
        return saved;
    }

    @Transactional
    public void deleteBanner(Long id) {
        if (!bannerRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Banner not found");
        }
        bannerRepository.deleteById(id);
        auditLogService.record("BANNER_DELETED", "BANNER", id);
    }

    @Transactional(readOnly = true)
    public Page<SiteLanguage> listLanguages(Pageable pageable) {
        return languageRepository.findAll(pageable);
    }

    @Transactional
    public SiteLanguage createLanguage(SiteLanguageDTO input) {
        String code = input.getCode().trim().toLowerCase(Locale.ROOT);
        if (languageRepository.existsById(code)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Language code already exists");
        }
        SiteLanguage language = new SiteLanguage();
        language.setCode(code);
        language.setName(input.getName().trim());
        language.setStatus(input.getStatus() == null ? "DRAFT" : input.getStatus().toUpperCase(Locale.ROOT));
        language.setCreatedAt(LocalDateTime.now());
        SiteLanguage saved = languageRepository.save(language);
        auditLogService.record("LANGUAGE_CREATED", "LANGUAGE", null);
        return saved;
    }

    @Transactional
    public SiteLanguage updateLanguage(String code, SiteLanguageDTO input) {
        SiteLanguage language = languageRepository.findById(code.toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Language not found"));
        language.setName(input.getName().trim());
        if (input.getStatus() != null) {
            language.setStatus(input.getStatus().toUpperCase(Locale.ROOT));
        }
        SiteLanguage saved = languageRepository.save(language);
        auditLogService.record("LANGUAGE_UPDATED", "LANGUAGE", null);
        return saved;
    }

    @Transactional
    public void deleteLanguage(String code) {
        SiteLanguage language = languageRepository.findById(code.toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Language not found"));
        if ("en".equalsIgnoreCase(language.getCode())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The default language cannot be removed");
        }
        languageRepository.delete(language);
        auditLogService.record("LANGUAGE_DELETED", "LANGUAGE", null);
    }

    @Transactional(readOnly = true)
    public Page<ThemeColor> listThemeColors(Pageable pageable) {
        return themeColorRepository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Page<ThemeColor> listUserThemeColors(Pageable pageable) {
        return themeColorRepository.findByColorKeyIsNotNullOrderByColorKeyAsc(pageable);
    }

    @Transactional
    public ThemeColor createThemeColor(ThemeColorDTO input) {
        if (themeColorRepository.existsByNameIgnoreCase(input.getName().trim())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A color with this name already exists");
        }
        ThemeColor color = new ThemeColor();
        color.setName(input.getName().trim());
        color.setHex(input.getHex().toUpperCase(Locale.ROOT));
        color.setCreatedAt(LocalDateTime.now());
        ThemeColor saved = themeColorRepository.save(color);
        auditLogService.record("THEME_COLOR_CREATED", "THEME_COLOR", saved.getId());
        return saved;
    }

    @Transactional
    public ThemeColor updateThemeColor(String colorKey, ThemeColorDTO input) {
        String normalized = colorKey == null ? "" : colorKey.trim().toUpperCase(Locale.ROOT);
        if (!Set.of("PRIMARY", "BACKGROUND", "SURFACE").contains(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown user theme color");
        }
        ThemeColor color = themeColorRepository.findByColorKey(normalized)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Theme color not found"));
        color.setHex(input.getHex().toUpperCase(Locale.ROOT));
        ThemeColor saved = themeColorRepository.save(color);
        auditLogService.record("THEME_COLOR_UPDATED", "THEME_COLOR", saved.getId());
        return saved;
    }

    @Transactional
    public void deleteThemeColor(Long id) {
        if (!themeColorRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Theme color not found");
        }
        ThemeColor color = themeColorRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Theme color not found"));
        if (color.getColorKey() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Core user theme colors cannot be removed");
        }
        themeColorRepository.delete(color);
        auditLogService.record("THEME_COLOR_DELETED", "THEME_COLOR", id);
    }

    @Transactional(readOnly = true)
    public Page<ThemeProfile> listThemeProfiles(Pageable pageable) {
        return themeProfileRepository.findAllByOrderByIsDefaultDescCreatedAtDesc(pageable);
    }

    @Transactional
    public ThemeProfile createThemeProfile(ThemeProfileDTO input) {
        if (themeProfileRepository.existsByNameIgnoreCase(input.getName().trim())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Theme profile name already exists");
        }
        if (input.isDefault()) {
            themeProfileRepository.findByIsDefaultTrue().ifPresent(existing -> {
                existing.setDefault(false);
                themeProfileRepository.save(existing);
            });
        }
        ThemeProfile profile = new ThemeProfile();
        profile.setName(input.getName().trim());
        profile.setMode(input.getMode().trim().toUpperCase(Locale.ROOT));
        profile.setPrimaryColor(input.getPrimaryColor().trim().toLowerCase(Locale.ROOT));
        profile.setBackgroundColor(input.getBackgroundColor().trim().toLowerCase(Locale.ROOT));
        profile.setSurfaceColor(input.getSurfaceColor().trim().toLowerCase(Locale.ROOT));
        profile.setTextColor(input.getTextColor().trim().toLowerCase(Locale.ROOT));
        profile.setAccentColor(input.getAccentColor().trim().toLowerCase(Locale.ROOT));
        profile.setDefault(input.isDefault());
        ThemeProfile saved = themeProfileRepository.save(profile);
        auditLogService.record("THEME_PROFILE_CREATED", "THEME_PROFILE", saved.getId());
        return saved;
    }

    @Transactional
    public ThemeProfile updateThemeProfile(Long id, ThemeProfileDTO input) {
        ThemeProfile profile = themeProfileRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Theme profile not found"));
        if (input.isDefault() && !profile.isDefault()) {
            themeProfileRepository.findByIsDefaultTrue().ifPresent(existing -> {
                existing.setDefault(false);
                themeProfileRepository.save(existing);
            });
        }
        profile.setName(input.getName().trim());
        profile.setMode(input.getMode().trim().toUpperCase(Locale.ROOT));
        profile.setPrimaryColor(input.getPrimaryColor().trim().toLowerCase(Locale.ROOT));
        profile.setBackgroundColor(input.getBackgroundColor().trim().toLowerCase(Locale.ROOT));
        profile.setSurfaceColor(input.getSurfaceColor().trim().toLowerCase(Locale.ROOT));
        profile.setTextColor(input.getTextColor().trim().toLowerCase(Locale.ROOT));
        profile.setAccentColor(input.getAccentColor().trim().toLowerCase(Locale.ROOT));
        profile.setDefault(input.isDefault());
        ThemeProfile saved = themeProfileRepository.save(profile);
        auditLogService.record("THEME_PROFILE_UPDATED", "THEME_PROFILE", saved.getId());
        return saved;
    }

    @Transactional
    public void deleteThemeProfile(Long id) {
        ThemeProfile profile = themeProfileRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Theme profile not found"));
        themeProfileRepository.delete(profile);
        auditLogService.record("THEME_PROFILE_DELETED", "THEME_PROFILE", id);
    }

    @Transactional(readOnly = true)
    public Page<NotificationBroadcastDTO> listNotificationCampaigns(Pageable pageable) {
        return campaignRepository.findAll(pageable).map(this::toCampaignDTO);
    }

    @Transactional
    public NotificationBroadcastDTO sendNotification(NotificationBroadcastDTO input, User admin) {
        String audience = input.getAudience().trim().toUpperCase(Locale.ROOT);
        if (!AUDIENCES.contains(audience)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown notification audience");
        }

        NotificationCampaign campaign = new NotificationCampaign();
        campaign.setTitle(input.getTitle().trim());
        campaign.setMessage(input.getMessage().trim());
        campaign.setAudience(audience);
        campaign.setCreatedBy(admin);
        campaign.setSentAt(LocalDateTime.now());
        campaign = campaignRepository.save(campaign);

        int recipients = jdbcTemplate.update("""
                INSERT INTO notifications (user_id, type, title, message, is_read, created_at, campaign_id)
                SELECT DISTINCT u.id, 'ADMIN_BROADCAST', ?, ?, false, CURRENT_TIMESTAMP, ?
                FROM users u
                WHERE COALESCE(u.status, 'ACTIVE') = 'ACTIVE'
                  AND (
                    ? = 'ALL'
                    OR (? = 'LISTENERS' AND EXISTS (
                        SELECT 1 FROM user_roles ur JOIN roles r ON r.id = ur.role_id
                        WHERE ur.user_id = u.id AND r.name = 'USER'
                    ) AND NOT EXISTS (
                        SELECT 1 FROM user_roles ur JOIN roles r ON r.id = ur.role_id
                        WHERE ur.user_id = u.id AND r.name IN ('ARTIST', 'ADMIN')
                    ))
                    OR (? = 'ARTISTS' AND EXISTS (
                        SELECT 1 FROM user_roles ur JOIN roles r ON r.id = ur.role_id
                        WHERE ur.user_id = u.id AND r.name = 'ARTIST'
                    ))
                    OR (? = 'ADMINS' AND EXISTS (
                        SELECT 1 FROM user_roles ur JOIN roles r ON r.id = ur.role_id
                        WHERE ur.user_id = u.id AND r.name = 'ADMIN'
                    ))
                  )
                """, campaign.getTitle(), campaign.getMessage(), campaign.getId(),
                audience, audience, audience, audience);
        campaign.setRecipientCount(recipients);
        NotificationCampaign saved = campaignRepository.save(campaign);
        auditLogService.record("NOTIFICATION_SENT", "NOTIFICATION_CAMPAIGN", saved.getId());
        return toCampaignDTO(saved);
    }

    @Transactional
    public void deleteNotificationCampaign(Long id) {
        if (!campaignRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification campaign not found");
        }
        campaignRepository.deleteById(id);
        auditLogService.record("NOTIFICATION_CAMPAIGN_DELETED", "NOTIFICATION_CAMPAIGN", id);
    }

    @Transactional(readOnly = true)
    public AdminDashboardDTO getDashboard(int days) {
        if (!ANALYTICS_RANGES.contains(days)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Range must be 7, 30 or 90 days");
        }
        LocalDate today = LocalDate.now();
        LocalDate start = today.minusDays(days - 1L);
        LocalDate previousStart = start.minusDays(days);
        LocalDate tomorrow = today.plusDays(1);
        Timestamp startAt = Timestamp.valueOf(start.atStartOfDay());
        Timestamp endAt = Timestamp.valueOf(tomorrow.atStartOfDay());
        Timestamp previousStartAt = Timestamp.valueOf(previousStart.atStartOfDay());

        AdminDashboardDTO dashboard = new AdminDashboardDTO();
        dashboard.setRangeDays(days);
        dashboard.setTotalUsers(count("SELECT COUNT(*) FROM users WHERE COALESCE(status, 'ACTIVE') <> 'DELETED'"));
        dashboard.setNewUsers(countBetween("users", "created_at", startAt, endAt));
        dashboard.setTotalSongs(count("SELECT COUNT(*) FROM songs"));
        dashboard.setNewSongs(countBetween("songs", "created_at", startAt, endAt));
        dashboard.setPlays(countBetween("history", "listened_at", startAt, endAt));
        dashboard.setPreviousPlays(countBetween("history", "listened_at", previousStartAt, startAt));
        dashboard.setPendingSongs(count("SELECT COUNT(*) FROM songs WHERE UPPER(status) = 'PENDING'"));
        dashboard.setPendingArtistRequests(count("SELECT COUNT(*) FROM artist_requests WHERE status = 'PENDING'"));
        dashboard.setOpenReports(count("SELECT COUNT(*) FROM reports WHERE UPPER(status) = 'OPEN'"));
        dashboard.setActivity(getDailyActivity(start, today));
        return dashboard;
    }

    private void applyBannerInput(AdminBanner banner, AdminBannerRequestDTO input) {
        banner.setTitle(input.getTitle().trim());
        banner.setEyebrow(blankToNull(input.getEyebrow()));
        banner.setDescription(blankToNull(input.getDescription()));
        banner.setButtonLabel(blankToNull(input.getButtonLabel()));
        banner.setPlacement(input.getPlacement().trim());
        banner.setTargetUrl(blankToNull(input.getTargetUrl()));
        banner.setImageUrl(blankToNull(input.getImageUrl()));
        banner.setImageFit(normalizeBannerImageOption(input.getImageFit(), "cover", BANNER_IMAGE_FITS, "image fit"));
        banner.setImagePosition(normalizeBannerImageOption(input.getImagePosition(), "center", BANNER_IMAGE_POSITIONS, "image position"));
    }

    private String normalizeBannerImageOption(String value, String defaultValue, Set<String> allowedValues, String fieldName) {
        if (value == null || value.isBlank()) return defaultValue;
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        if (!allowedValues.contains(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid banner " + fieldName);
        }
        return normalized;
    }

    private long count(String sql) {
        Long count = jdbcTemplate.queryForObject(sql, Long.class);
        return count == null ? 0 : count;
    }

    private long countBetween(String table, String column, Timestamp start, Timestamp end) {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM " + table + " WHERE " + column + " >= ? AND " + column + " < ?",
                Long.class, start, end);
        return count == null ? 0 : count;
    }

    private List<AdminDashboardDTO.DailyActivity> getDailyActivity(LocalDate start, LocalDate end) {
        return jdbcTemplate.query("""
                SELECT days.activity_date::date AS activity_date,
                       COALESCE(uploads.total, 0) AS uploads,
                       COALESCE(plays.total, 0) AS plays
                FROM generate_series(?::date, ?::date, interval '1 day') AS days(activity_date)
                LEFT JOIN (
                    SELECT created_at::date AS activity_date, COUNT(*) AS total
                    FROM songs
                    WHERE created_at >= ? AND created_at < ?::date + interval '1 day'
                    GROUP BY created_at::date
                ) uploads ON uploads.activity_date = days.activity_date::date
                LEFT JOIN (
                    SELECT listened_at::date AS activity_date, COUNT(*) AS total
                    FROM history
                    WHERE listened_at >= ? AND listened_at < ?::date + interval '1 day'
                    GROUP BY listened_at::date
                ) plays ON plays.activity_date = days.activity_date::date
                ORDER BY activity_date
                """,
                (rs, rowNum) -> {
                    AdminDashboardDTO.DailyActivity item = new AdminDashboardDTO.DailyActivity();
                    item.setDate(rs.getDate("activity_date").toLocalDate());
                    item.setUploads(rs.getLong("uploads"));
                    item.setPlays(rs.getLong("plays"));
                    return item;
                },
                Date.valueOf(start), Date.valueOf(end),
                Timestamp.valueOf(start.atStartOfDay()), Date.valueOf(end),
                Timestamp.valueOf(start.atStartOfDay()), Date.valueOf(end));
    }

    private NotificationBroadcastDTO toCampaignDTO(NotificationCampaign campaign) {
        NotificationBroadcastDTO dto = new NotificationBroadcastDTO();
        dto.setId(campaign.getId());
        dto.setTitle(campaign.getTitle());
        dto.setMessage(campaign.getMessage());
        dto.setAudience(campaign.getAudience());
        dto.setRecipientCount(campaign.getRecipientCount());
        dto.setSentAt(campaign.getSentAt());
        return dto;
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
