package com.ms.app.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class NotificationBroadcastDTO {
    private Long id;

    @NotBlank
    @Size(max = 100)
    private String title;

    @NotBlank
    @Size(max = 500)
    private String message;

    @NotBlank
    @Pattern(regexp = "ALL|LISTENERS|ARTISTS|ADMINS")
    private String audience;

    private Integer recipientCount;
    private java.time.LocalDateTime sentAt;
}
