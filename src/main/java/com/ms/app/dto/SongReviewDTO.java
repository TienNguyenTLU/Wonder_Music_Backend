package com.ms.app.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.time.LocalDate;

@Getter
@Setter
public class SongReviewDTO {
    private Long id;
    private String title;
    private String description;
    private String fileUrl;
    private String coverUrl;
    private Integer duration;
    private String status;
    @JsonProperty("isPublic")
    private boolean isPublic;
    private String moderationReason;
    private String moderationNote;
    private LocalDateTime createdAt;
    private LocalDate releaseDate;
    private String artistName;
    private Long uploaderId;
    private String uploaderName;
}
