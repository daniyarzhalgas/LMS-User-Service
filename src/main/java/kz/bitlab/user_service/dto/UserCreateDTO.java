package kz.bitlab.user_service.dto;

import lombok.*;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
public class UserCreateDTO {
    private String email;
    private String username;
    private String firstname;
    private String lastname;
    private String password;
}
