package com.ms.app.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class SongUploadDTO {
    @NotBlank
    @Size(min = 2, max = 200)
    private String title;

    @Size(max = 2000)
    private String description;

    private LocalDate releaseDate;

    private Long artistId;

    @NotNull
    private Long genreId;

    @NotNull
    private Boolean isPublic;
}
