package kz.bitlab.user_service.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserSignInDTO {
    private String username;
    private String password;
}
