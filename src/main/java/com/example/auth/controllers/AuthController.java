package com.example.auth.controllers;


import com.example.auth.dto.LoginResponse;
import com.example.auth.dto.UserRequest;
import com.example.auth.services.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import java.util.Map;

@RestController
@RequestMapping(path = "/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @GetMapping("/test-connection")
    public ResponseEntity<String> testConnection() {

        String connected = authService.testKeycloakConnection();

        if (connected != null) {
            return ResponseEntity.ok(connected);
        }

        return ResponseEntity
                .status(500)
                .body("Keycloak connection failed");
    }

    @PostMapping("/create-user")
    public ResponseEntity<String> createUser(@Valid @RequestBody UserRequest newUser) {

        authService.createUser(newUser);

        return ResponseEntity
                .status(201)
                .body("User created successfully");
    }

    @PostMapping("/login")
    public ResponseEntity<Void> loginUser(
            @Valid @RequestBody UserRequest request) {

        LoginResponse response = authService.loginUser(request);

        ResponseCookie accessCookie = ResponseCookie.from(
                        "accessToken",
                        response.accessToken()
                )
                .httpOnly(true)
                .secure(false)
                .path("/")
                .maxAge(response.expiresIn())
                .sameSite("Lax")
                .build();

        ResponseCookie refreshCookie = ResponseCookie.from(
                        "refreshToken",
                        response.refreshToken()
                )
                .httpOnly(true)
                .secure(false)
                .path("/")
                .maxAge(7 * 24 * 60 * 60)
                .sameSite("Lax")
                .build();

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, accessCookie.toString())
                .header(HttpHeaders.SET_COOKIE, refreshCookie.toString())
                .build();
    }

    @PostMapping("/refresh-token")
    public ResponseEntity<LoginResponse> refreshToken(
            @CookieValue("refreshToken") String refreshToken) {

        LoginResponse response = authService.refreshToken(refreshToken);

        ResponseCookie accessCookie = ResponseCookie.from(
                        "accessToken",
                        response.accessToken()
                )
                .httpOnly(true)
                .secure(false)
                .path("/")
                .maxAge(response.expiresIn())
                .sameSite("Lax")
                .build();

        ResponseCookie refreshCookie = ResponseCookie.from(
                        "refreshToken",
                        response.refreshToken()
                )
                .httpOnly(true)
                .secure(false)
                .path("/")
                .maxAge(7 * 24 * 60 * 60)
                .sameSite("Lax")
                .build();

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, accessCookie.toString())
                .header(HttpHeaders.SET_COOKIE, refreshCookie.toString())
                .build();
    }



    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = "refreshToken", required = false)
            String refreshToken) {

        if (refreshToken != null && !refreshToken.isBlank()) {
            authService.logout(refreshToken);
        }

        ResponseCookie accessCookie = ResponseCookie.from("accessToken", "")
                .httpOnly(true)
                .secure(false)
                .path("/")
                .maxAge(0)
                .sameSite("Lax")
                .build();

        ResponseCookie refreshCookie = ResponseCookie.from("refreshToken", "")
                .httpOnly(true)
                .secure(false)
                .path("/")
                .maxAge(0)
                .sameSite("Lax")
                .build();

        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, accessCookie.toString())
                .header(HttpHeaders.SET_COOKIE, refreshCookie.toString())
                .build();
    }




//    @PostMapping("/login")
//    public ResponseEntity<String> authenticate(
//            @RequestBody AuthenticationRequests request) {
//
//         String token = authService.login(request);
//
//        return ResponseEntity.ok(token);
//    }
//
//    @PostMapping("/register")
//    public ResponseEntity<String> register(
//            @RequestBody AuthenticationRequests request) {
//
//        authService.register(request);
//
//        return ResponseEntity.ok("User registered successfully");
//    }
}
