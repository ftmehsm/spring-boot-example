package com.example.auth.services;


import com.example.auth.client.KeycloakAdminClient;
import com.example.auth.dto.LoginResponse;
import com.example.auth.dto.UserRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@RequiredArgsConstructor
@Service
public class AuthService {
    private final KeycloakAdminClient keycloakAdminClient;

    // تست اتصال به Keycloak
    public String testKeycloakConnection() {

        String token = keycloakAdminClient.getAdminAccessToken();

        return token;
    }

    // تست ساخت کاربر در Keycloak
    public void createUser(UserRequest newUser) {

        String email = newUser.getEmail();
        String password = newUser.getPassword();

        if (keycloakAdminClient.userExistsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email already exists"
            );
        }
        keycloakAdminClient.createUser(email,password);
    }

    public LoginResponse loginUser(UserRequest user){
        String email = user.getEmail();
        String password = user.getPassword();
        return keycloakAdminClient.login(email,password);
    }

    public void logout(String refreshToken) {
        keycloakAdminClient.logout(refreshToken);
    }

    public LoginResponse refreshToken(String refreshToken) {
        return keycloakAdminClient.refreshToken(refreshToken);
    }
//    public String login(AuthenticationRequests request){
//        Authentication authentication =
//                authenticationManager.authenticate(
//                        new UsernamePasswordAuthenticationToken(
//                                request.getEmail(),
//                                request.getPassword()
//                        )
//                );
//
//        UserDetails user = (UserDetails) authentication.getPrincipal();
//        return jwtUtil.generateToken(user);
//    }
//
//    public void register(AuthenticationRequests request) {
//
//        if (userRepository.existsByEmail(request.getEmail())) {
//            throw new IllegalArgumentException("Email already exists");
//        }
//
//        AppUser appUser = com.example.auth.entities.AppUser.builder()
//                .email(request.getEmail())
//                .password(passwordEncoder.encode(request.getPassword()))
//                .role("ROLE_USER")
//                .build();
//
//        userRepository.save(appUser);
//    }
}
