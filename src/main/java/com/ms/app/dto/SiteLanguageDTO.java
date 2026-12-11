package com.ms.app.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SiteLanguageDTO {
    @NotBlank
    @Pattern(regexp = "[A-Za-z]{2,3}(-[A-Za-z0-9]{2,8})?")
    private String code;

    @NotBlank
    @Size(max = 100)
    private String name;

    @Pattern(regexp = "PUBLISHED|DRAFT")
    private String status;
}
