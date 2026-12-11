package com.ms.app.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SongReportSubmissionDTO {
    @NotBlank
    private String reason;

    @Size(max = 2000)
    private String description;
}
