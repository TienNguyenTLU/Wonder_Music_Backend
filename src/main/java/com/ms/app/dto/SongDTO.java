package com.ms.app.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.time.LocalDate;

@Getter
@Setter
public class SongDTO {
    private Long id;

    @NotBlank(message = "Title is required")
    @Size(min = 1, max = 150, message = "Title must be between 1 and 150 characters")
    private String title;

    @Size(max = 500, message = "Description must be at most 500 characters")
    private String description;

    private String fileUrl;
    private String coverUrl;
    private Integer duration;
    private String status;

    @JsonProperty("isPublic")
    private boolean isPublic;

    private LocalDateTime createdAt;
    private LocalDate releaseDate;

    private Long userId;
    private String uploaderUsername;

    @NotNull(message = "Artist is required")
    private Long artistId;
    private String artistName;

    @NotNull(message = "Genre is required")
    private Long genreId;
    private String genreName;
}
