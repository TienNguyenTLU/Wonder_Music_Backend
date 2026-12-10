package com.ms.app.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class ArtistRequestDTO {
    private Long id;
    private Long userId;
    private String name;
    private String email;
    private String displayname;
    private String bio;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime resolvedAt;
    private String resolutionNote;
}
