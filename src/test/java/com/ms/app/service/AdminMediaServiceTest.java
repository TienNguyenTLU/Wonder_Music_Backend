package com.ms.app.service;

import com.ms.app.model.AdminMediaImage;
import com.ms.app.model.User;
import com.ms.app.repository.AdminMediaImageRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminMediaServiceTest {
    @Mock
    private AdminMediaImageRepository imageRepository;

    @Mock
    private CloudinaryService cloudinaryService;

    @Mock
    private AdminAuditLogService auditLogService;

    @InjectMocks
    private AdminMediaService adminMediaService;

    @Test
    void uploadUsesRequestedFilenameForCloudinaryAndLibraryEntry() throws Exception {
        byte[] pngHeader = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
        MockMultipartFile file = new MockMultipartFile("file", "source.png", "image/png", pngHeader);
        User admin = new User();
        when(cloudinaryService.uploadAdminImage(eq(file), anyString())).thenAnswer(invocation -> Map.of(
                "secure_url", "https://cdn.example/image.png",
                "public_id", invocation.getArgument(1)));
        when(imageRepository.save(any(AdminMediaImage.class))).thenAnswer(invocation -> {
            AdminMediaImage image = invocation.getArgument(0);
            image.setId(42L);
            return image;
        });

        var uploaded = adminMediaService.upload(file, "  summer campaign  ", admin);

        ArgumentCaptor<String> publicId = ArgumentCaptor.forClass(String.class);
        verify(cloudinaryService).uploadAdminImage(eq(file), publicId.capture());
        assertEquals("summer-campaign.png", uploaded.getOriginalFilename());
        assertEquals("png", uploaded.getFormat());
        assertEquals("https://cdn.example/image.png", uploaded.getUrl());
        org.junit.jupiter.api.Assertions.assertTrue(publicId.getValue().matches(
                "summer-campaign-[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"));
        verify(auditLogService).record("MEDIA_IMAGE_UPLOADED", "MEDIA_IMAGE", 42L);
    }
}
