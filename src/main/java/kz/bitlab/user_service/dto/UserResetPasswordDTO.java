package kz.bitlab.user_service.dto;

import lombok.*;

@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserResetPasswordDTO {
    private String newPassword;
}
