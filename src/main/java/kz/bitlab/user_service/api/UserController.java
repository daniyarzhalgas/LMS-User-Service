package kz.bitlab.user_service.api;

import kz.bitlab.user_service.dto.UserCreateDTO;
import kz.bitlab.user_service.dto.UserResetPasswordDTO;
import kz.bitlab.user_service.dto.UserSignInDTO;
import kz.bitlab.user_service.service.KeyCloakService;
import kz.bitlab.user_service.utils.UserUtils;
import lombok.RequiredArgsConstructor;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final KeyCloakService keyCloakService;

    @PostMapping("/create")
    @PreAuthorize("hasRole('ADMIN')")
    public UserRepresentation createUser(@RequestBody UserCreateDTO userCreateDTO) {
        return keyCloakService.createUser(userCreateDTO);
    }

    @PostMapping("sign-in")
    public String signIn(@RequestBody UserSignInDTO userSignInDTO) {
        return keyCloakService.signIn(userSignInDTO);
    }

    @PostMapping("/reset-password")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<String> resetPassword(@RequestBody UserResetPasswordDTO userResetPasswordDTO) {
        String currentUsername = UserUtils.getCurrentUserName();

        if (currentUsername == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Could not identify username");
        }

        try {
            keyCloakService.changePassword(currentUsername, userResetPasswordDTO.getNewPassword());
            return ResponseEntity.ok("password changed");
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error on changing password");
        }
    }
}
