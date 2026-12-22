package com.ms.app.dto;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class UserDTO {
    private Long id;
    private String email;
    private String avatarUrl;
    private String displayname;
    private String backgroundUrl;
    private String bio;
    private List<String> roles;
    private Long themeProfileId;
}
