package com.ms.app.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ThemeProfileDTO {
    private Long id;

    @NotBlank
    @Size(max = 80)
    private String name;

    @NotBlank
    @Pattern(regexp = "DARK|LIGHT", message = "mode must be DARK or LIGHT")
    private String mode;

    @NotBlank
    @Pattern(regexp = "#[A-Fa-f0-9]{6}")
    private String primaryColor;

    @NotBlank
    @Pattern(regexp = "#[A-Fa-f0-9]{6}")
    private String backgroundColor;

    @NotBlank
    @Pattern(regexp = "#[A-Fa-f0-9]{6}")
    private String surfaceColor;

    @NotBlank
    @Pattern(regexp = "#[A-Fa-f0-9]{6}")
    private String textColor;

    @NotBlank
    @Pattern(regexp = "#[A-Fa-f0-9]{6}")
    private String accentColor;

    private boolean isDefault;
}
