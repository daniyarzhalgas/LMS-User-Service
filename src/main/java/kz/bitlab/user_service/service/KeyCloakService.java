package kz.bitlab.user_service.service;

import kz.bitlab.user_service.dto.AuthenticationResponse;
import kz.bitlab.user_service.dto.UserCreateDTO;
import kz.bitlab.user_service.dto.UserSignInDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.resource.RoleResource;
import org.keycloak.admin.client.resource.RolesResource;
import org.keycloak.representations.idm.CredentialRepresentation;
import org.keycloak.representations.idm.RoleRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.client.RestTemplate;

import javax.ws.rs.core.Response;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
@RequiredArgsConstructor

public class KeyCloakService {

    private final Keycloak keycloak;
    private final RestTemplate restTemplate;

    @Value("${keycloak.url}")
    private String url;

    @Value("${keycloak.realm}")
    private String realm;

    @Value("${keycloak.client}")
    private String client;

    @Value("${keycloak.client-secret}")
    private String clientSecret;

    public UserRepresentation createUser(UserCreateDTO user) {
        UserRepresentation newUser = new UserRepresentation();
        newUser.setEmail(user.getEmail());
        newUser.setUsername(user.getUsername());
        newUser.setFirstName(user.getFirstname());
        newUser.setLastName(user.getLastname());
        newUser.setEnabled(true);


        Response response = keycloak.realm(realm).users().create(newUser);

        if (response.getStatus() != HttpStatus.CREATED.value()) {
            String errorMessage = response.readEntity(String.class);
            log.error("Error on creating user: {} - {}", response.getStatus(), errorMessage);
            throw new RuntimeException("Failed to create user: " + errorMessage);
        }

        List<UserRepresentation> searchUser = keycloak.realm(realm).users().search(user.getUsername());
        UserRepresentation createdUser = searchUser.get(0);

        // теперь задаём пароль отдельно
        CredentialRepresentation credential = new CredentialRepresentation();
        credential.setType(CredentialRepresentation.PASSWORD);
        credential.setValue(user.getPassword());
        credential.setTemporary(false);

        keycloak.realm(realm).users().get(createdUser.getId()).resetPassword(credential);

        List<RoleRepresentation> roles = keycloak.realm(realm).roles().list();
        roles.forEach(r -> log.info("Realm role: {}", r.getName()));


        RolesResource rolesResource = getRolesResource();
        RoleRepresentation roleRepresentation = rolesResource.get("USER").toRepresentation();

        keycloak.realm(realm)
                .users()
                .get(createdUser.getId())
                .roles()
                .realmLevel()
                .add(Collections.singletonList(roleRepresentation));


        return createdUser;
    }


    public AuthenticationResponse signIn(UserSignInDTO userSignInDTO) {
        String tokenEndPoint = url + "/realms/" + realm + "/protocol/openid-connect/token";
        MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();
        formData.add("grant_type", "password");
        formData.add("client_id", client);
        formData.add("client_secret", clientSecret);
        formData.add("username", userSignInDTO.getUsername());
        formData.add("password", userSignInDTO.getPassword());

        HttpHeaders httpHeaders = new HttpHeaders();

        httpHeaders.add("Content-Type", "application/x-www-form-urlencoded");

        ResponseEntity<Map> response =
                restTemplate.postForEntity(tokenEndPoint, new HttpEntity<>(formData, httpHeaders), Map.class);
        Map<String, Object> responseBody = response.getBody();

        if (!response.getStatusCode().is2xxSuccessful() || responseBody == null) {
            log.error("Error on signing in!");
            throw new RuntimeException("Failed to authenticate");
        }
        return AuthenticationResponse.builder()
                .accessToken(String.valueOf(responseBody.get("access_token")))
                .refreshToken(String.valueOf(responseBody.get("refresh_token")))
                .build();
    }

    public AuthenticationResponse refreshToken(String refreshToken) {
        String tokenEndPoint = url + "/realms/" + realm + "/protocol/openid-connect/token";
        MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();
        formData.add("grant_type", "refresh_token");
        formData.add("client_id", client);
        formData.add("client_secret", clientSecret);
        formData.add("refresh_token", refreshToken);
        HttpHeaders httpHeaders = new HttpHeaders();

        httpHeaders.add("Content-Type", "application/x-www-form-urlencoded");

        ResponseEntity<Map> response =
                restTemplate.postForEntity(tokenEndPoint, new HttpEntity<>(formData, httpHeaders), Map.class);
        Map<String, Object> responseBody = response.getBody();

        if (!response.getStatusCode().is2xxSuccessful() || responseBody == null) {
            log.error("Error on refreshing token in!");
            throw new RuntimeException("Failed to refreshing token");
        }
        return AuthenticationResponse.builder()
                .accessToken(String.valueOf(responseBody.get("access_token")))
                .refreshToken(String.valueOf(responseBody.get("refresh_token")))
                .build();
    }

    public void changePassword(String username, String newPassword) {
        List<UserRepresentation> users = keycloak
                .realm(realm)
                .users()
                .search(username);

        if (users.isEmpty()) {
            log.error("User not found to change");
            throw new RuntimeException("User not found with username: " + username);
        }

        UserRepresentation user = users.get(0);

        CredentialRepresentation credentialRepresentation = new CredentialRepresentation();
        credentialRepresentation.setType(CredentialRepresentation.PASSWORD);
        credentialRepresentation.setValue(newPassword);
        credentialRepresentation.setTemporary(false);

        keycloak
                .realm(realm)
                .users()
                .get(user.getId())
                .resetPassword(credentialRepresentation);
        log.info("password changed");
    }

    private RolesResource getRolesResource() {
        return keycloak.realm(realm).roles();
    }
}
