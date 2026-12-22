package com.ms.app.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
public class AlbumDTO {
    private Long id;
    private Long artistId;

    @NotBlank(message = "Album title is required")
    @Size(max = 150, message = "Album title must be 150 characters or fewer")
    private String title;

    @Size(max = 2000, message = "Description must be 2000 characters or fewer")
    private String description;

    @Size(max = 500, message = "Cover URL must be 500 characters or fewer")
    private String coverUrl;

    private String status;
    private boolean isPublic;
    private LocalDateTime createdAt;
    private LocalDateTime releasedAt;
    private LocalDate releaseDate;
    private List<Long> songIds;
    private String artistName;
    private double averageRating;
    private long ratingCount;
}
