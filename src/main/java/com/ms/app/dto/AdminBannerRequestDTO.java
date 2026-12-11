package com.ms.app.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminBannerRequestDTO {
    @NotBlank
    @Size(max = 200)
    private String title;

    @NotBlank
    @Size(max = 80)
    private String placement;

    @Size(max = 120)
    private String eyebrow;

    @Size(max = 2000)
    private String description;

    @Size(max = 80)
    private String buttonLabel;

    @Size(max = 500)
    private String targetUrl;

    @Size(max = 500)
    private String imageUrl;

    @Pattern(regexp = "cover|contain")
    private String imageFit;

    @Pattern(regexp = "center|top|bottom|left|right")
    private String imagePosition;
}
