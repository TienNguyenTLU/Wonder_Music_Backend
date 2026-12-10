package com.ms.app.dto;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ArtistRequestSubmissionDTO {
    @Size(max = 150)
    private String name;

    private String bio;
}
