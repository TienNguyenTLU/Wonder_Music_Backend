package com.ms.app.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class SongReportDTO {
    private Long id;
    private Long songId;
    private String songTitle;
    private String uploaderName;
    private Long reporterId;
    private String reporterName;
    private String reason;
    private String description;
    private String status;
    private String resolutionNote;
    private LocalDateTime createdAt;
}
