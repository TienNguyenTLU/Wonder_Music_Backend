package com.ms.app.dto;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class UserDTO {
    private String email;
    private String avatarUrl;
    private String displayname;
    private List<String> roles;
}
