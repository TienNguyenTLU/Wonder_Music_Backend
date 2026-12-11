package com.ms.app.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class AdminMediaImageDTO {
    private Long id;
    private String url;
    private String publicId;
    private String originalFilename;
    private String format;
    private long fileSizeBytes;
    private LocalDateTime createdAt;
}
