package com.ms.app.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
public class UserAdminDTO {
    private Long id;
    private String username;
    private String email;
    private String displayname;
    private String avatarUrl;
    private String status;
    private LocalDateTime createdAt;
    private List<String> roles;
}
