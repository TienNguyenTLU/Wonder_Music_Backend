package com.ms.app.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class RatedPlaylistDTO {
    private Long id;
    private String name;
    private String description;
    private String coverUrl;
    private String wallpaperUrl;
    private Boolean isPublic;
    private LocalDateTime createdAt;
    private Long userId;
    private double averageRating;
    private long ratingCount;
}
