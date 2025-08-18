package kz.bitlab.user_service.api;

import kz.bitlab.user_service.dto.*;
import kz.bitlab.user_service.service.KeyCloakService;
import kz.bitlab.user_service.utils.UserUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final KeyCloakService keyCloakService;

    @PostMapping("/create")
    @PreAuthorize("hasAnyRole('ADMIN')")
    public UserRepresentation createUser(@RequestBody UserCreateDTO userCreateDTO) {
        log.info(userCreateDTO.getUsername());
        return keyCloakService.createUser(userCreateDTO);
    }

    @PostMapping("sign-in")
    public AuthenticationResponse signIn(@RequestBody UserSignInDTO userSignInDTO) {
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

    @PostMapping("/refresh-token")
    public AuthenticationResponse refreshToken(@RequestBody RefreshTokenDto refreshTokenDto){
        return keyCloakService.refreshToken(refreshTokenDto.getRefreshToken());
    }
}
