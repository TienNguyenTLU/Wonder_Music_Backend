package com.ms.app.service;

import com.ms.app.dto.AdminMediaImageDTO;
import com.ms.app.model.AdminMediaImage;
import com.ms.app.model.User;
import com.ms.app.repository.AdminMediaImageRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class AdminMediaService {
    private static final long MAX_IMAGE_SIZE_BYTES = 10L * 1024 * 1024;
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg", "image/png", "image/webp", "image/gif", "image/avif"
    );

    private final AdminMediaImageRepository imageRepository;
    private final CloudinaryService cloudinaryService;
    private final AdminAuditLogService auditLogService;

    public AdminMediaService(AdminMediaImageRepository imageRepository,
                             CloudinaryService cloudinaryService,
                             AdminAuditLogService auditLogService) {
        this.imageRepository = imageRepository;
        this.cloudinaryService = cloudinaryService;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public Page<AdminMediaImageDTO> list(int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Page must be non-negative and size between 1 and 100");
        }
        return imageRepository.findAll(PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")))
                .map(this::toDTO);
    }

    @Transactional
    public AdminMediaImageDTO upload(MultipartFile file, String requestedFilename, User admin) {
        String filename = validateImage(file, requestedFilename);
        String format = formatFor(file.getContentType());
        String publicId = filename + "-" + UUID.randomUUID();
        Map result;
        try {
            result = cloudinaryService.uploadAdminImage(file, publicId);
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Image upload to Cloudinary failed", exception);
        }

        String secureUrl = (String) result.get("secure_url");
        String uploadedPublicId = (String) result.get("public_id");
        if (secureUrl == null || uploadedPublicId == null) {
            throw new IllegalStateException("Cloudinary did not return the uploaded image URL and public ID");
        }

        AdminMediaImage image = new AdminMediaImage();
        image.setSecureUrl(secureUrl);
        image.setPublicId(uploadedPublicId);
        image.setOriginalFilename(filename + "." + format);
        image.setFormat(format);
        image.setFileSizeBytes(file.getSize());
        image.setUploadedBy(admin);
        AdminMediaImage saved = imageRepository.save(image);
        auditLogService.record("MEDIA_IMAGE_UPLOADED", "MEDIA_IMAGE", saved.getId());
        return toDTO(saved);
    }

    private String validateImage(MultipartFile file, String requestedFilename) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select an image file to upload");
        }
        String filename = normalizeFilename(requestedFilename);
        String contentType = file.getContentType();
        String normalizedContentType = contentType == null
                ? ""
                : contentType.split(";", 2)[0].trim().toLowerCase(Locale.ROOT);
        if (!ALLOWED_CONTENT_TYPES.contains(normalizedContentType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only JPEG, PNG, WebP, GIF and AVIF images are supported");
        }
        if (file.getSize() > MAX_IMAGE_SIZE_BYTES) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Image must be 10 MB or smaller");
        }
        try (InputStream input = file.getInputStream()) {
            if (!matchesImageSignature(normalizedContentType, input.readNBytes(32))) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The file content does not match a supported image format");
            }
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The image file could not be read", exception);
        }
        return filename;
    }

    private String normalizeFilename(String requestedFilename) {
        if (requestedFilename == null || requestedFilename.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Image filename is required");
        }
        String filename = requestedFilename.trim()
                .replaceFirst("(?i)\\.(jpg|jpeg|png|webp|gif|avif)$", "")
                .replaceAll("[\\\\/]", "-")
                .replaceAll("[^\\p{L}\\p{N}_-]+", "-")
                .replaceAll("-{2,}", "-")
                .replaceAll("^-|-$", "");
        if (filename.isBlank() || filename.length() > 180) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Image filename must contain 1 to 180 letters, numbers, dashes or underscores");
        }
        return filename;
    }

    private String formatFor(String contentType) {
        return switch (contentType.split(";", 2)[0].trim().toLowerCase(Locale.ROOT)) {
            case "image/jpeg" -> "jpg";
            case "image/png" -> "png";
            case "image/webp" -> "webp";
            case "image/gif" -> "gif";
            case "image/avif" -> "avif";
            default -> throw new IllegalStateException("Validated image type has no file extension");
        };
    }

    private boolean matchesImageSignature(String contentType, byte[] header) {
        return switch (contentType) {
            case "image/jpeg" -> header.length >= 3
                    && (header[0] & 0xFF) == 0xFF && (header[1] & 0xFF) == 0xD8 && (header[2] & 0xFF) == 0xFF;
            case "image/png" -> header.length >= 8
                    && (header[0] & 0xFF) == 0x89 && header[1] == 'P' && header[2] == 'N' && header[3] == 'G'
                    && header[4] == 0x0D && header[5] == 0x0A && header[6] == 0x1A && header[7] == 0x0A;
            case "image/gif" -> header.length >= 6
                    && new String(header, 0, 6, java.nio.charset.StandardCharsets.US_ASCII).matches("GIF8[79]a");
            case "image/webp" -> header.length >= 12
                    && new String(header, 0, 4, java.nio.charset.StandardCharsets.US_ASCII).equals("RIFF")
                    && new String(header, 8, 4, java.nio.charset.StandardCharsets.US_ASCII).equals("WEBP");
            case "image/avif" -> header.length >= 12
                    && new String(header, 4, 4, java.nio.charset.StandardCharsets.US_ASCII).equals("ftyp")
                    && hasAvifBrand(header);
            default -> false;
        };
    }

    private boolean hasAvifBrand(byte[] header) {
        for (int offset = 8; offset + 4 <= header.length; offset += 4) {
            String brand = new String(header, offset, 4, java.nio.charset.StandardCharsets.US_ASCII);
            if ("avif".equals(brand) || "avis".equals(brand)) return true;
        }
        return false;
    }

    private AdminMediaImageDTO toDTO(AdminMediaImage image) {
        AdminMediaImageDTO dto = new AdminMediaImageDTO();
        dto.setId(image.getId());
        dto.setUrl(image.getSecureUrl());
        dto.setPublicId(image.getPublicId());
        dto.setOriginalFilename(image.getOriginalFilename());
        dto.setFormat(image.getFormat());
        dto.setFileSizeBytes(image.getFileSizeBytes());
        dto.setCreatedAt(image.getCreatedAt());
        return dto;
    }
}
