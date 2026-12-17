package com.ms.app.service;

import com.ms.app.dto.AdminBannerRequestDTO;
import com.ms.app.model.AdminBanner;
import com.ms.app.repository.AdminBannerRepository;
import com.ms.app.repository.NotificationCampaignRepository;
import com.ms.app.repository.SiteLanguageRepository;
import com.ms.app.repository.ThemeColorRepository;
import com.ms.app.repository.ThemeProfileRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminOperationsServiceTest {
    @Mock private AdminBannerRepository bannerRepository;
    @Mock private SiteLanguageRepository languageRepository;
    @Mock private ThemeColorRepository themeColorRepository;
    @Mock private ThemeProfileRepository themeProfileRepository;
    @Mock private NotificationCampaignRepository campaignRepository;
    @Mock private JdbcTemplate jdbcTemplate;
    @Mock private AdminAuditLogService auditLogService;
    @InjectMocks private AdminOperationsService service;

    @Test
    void createsBannerWithDraftStatusAndAuditLog() {
        AdminBannerRequestDTO input = new AdminBannerRequestDTO();
        input.setTitle("Summer");
        input.setPlacement("hero");
        input.setImageUrl("https://cdn.example/banner.jpg");
        input.setImageFit("cover");
        input.setImagePosition("center");
        when(bannerRepository.save(any(AdminBanner.class))).thenAnswer(invocation -> {
            AdminBanner banner = invocation.getArgument(0);
            banner.setId(8L);
            return banner;
        });

        AdminBanner result = service.createBanner(input);

        assertEquals("Summer", result.getTitle());
        assertEquals("DRAFT", result.getStatus());
        verify(auditLogService).record("BANNER_CREATED", "BANNER", 8L);
    }

    @Test
    void rejectsUnknownBannerStatus() {
        assertThrows(ResponseStatusException.class,
                () -> service.updateBannerStatus(8L, "ARCHIVED"));
    }

    @Test
    void updatesBannerStatus() {
        AdminBanner banner = new AdminBanner();
        banner.setId(8L);
        when(bannerRepository.findById(8L)).thenReturn(Optional.of(banner));
        when(bannerRepository.save(any(AdminBanner.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AdminBanner result = service.updateBannerStatus(8L, " live ");

        assertEquals("LIVE", result.getStatus());
        verify(auditLogService).record("BANNER_STATUS_CHANGED", "BANNER", 8L);
    }

    @Test
    void preventsDeletingDefaultEnglishLanguage() {
        com.ms.app.model.SiteLanguage language = new com.ms.app.model.SiteLanguage();
        language.setCode("en");
        when(languageRepository.findById("en")).thenReturn(Optional.of(language));

        assertThrows(ResponseStatusException.class, () -> service.deleteLanguage("EN"));
    }

    @Test
    void rejectsInvalidDashboardRange() {
        assertThrows(ResponseStatusException.class, () -> service.getDashboard(14));
    }
}
