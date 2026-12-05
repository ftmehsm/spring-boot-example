
package com.example.auth.service;

import com.example.auth.client.KeycloakAdminClient;
import com.example.auth.dto.LoginResponse;
import com.example.auth.dto.UserRequest;
import com.example.auth.services.AuthService;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.assertj.core.api.Assertions.assertThat;

import org.springframework.web.client.HttpClientErrorException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private KeycloakAdminClient keycloakAdminClient;

    @InjectMocks
    private AuthService authService;

    @Test
    void shouldLoginUserSuccessfully() {

        // Arrange: آماده‌سازی اطلاعات ورودی

        UserRequest user = new UserRequest();
        user.setEmail("test@example.com");
        user.setPassword("123456");

        LoginResponse expectedResponse = new LoginResponse(
                "access-token-test",
                "refresh-token-test",
                300L
        );

        when(keycloakAdminClient.login(
                "test@example.com",
                "123456"
        )).thenReturn(expectedResponse);

        // Act: اجرای متد واقعی سرویس

        LoginResponse result = authService.loginUser(user);

        // Assert: بررسی نتیجه

        assertThat(result).isEqualTo(expectedResponse);

        verify(keycloakAdminClient).login(
                "test@example.com",
                "123456"
        );
    }


    @Test
    void shouldThrowExceptionWhenLoginFails() {

        // Arrange
        UserRequest user = new UserRequest();
        user.setEmail("test@example.com");
        user.setPassword("wrong-password");

        when(keycloakAdminClient.login(
                "test@example.com",
                "wrong-password"
        )).thenThrow(
                HttpClientErrorException.create(
                        HttpStatus.UNAUTHORIZED,
                        "Unauthorized",
                        null,
                        null,
                        null
                )
        );

        // Act & Assert
        assertThatThrownBy(() ->
                authService.loginUser(user)
        ).isInstanceOf(HttpClientErrorException.class);

        verify(keycloakAdminClient).login(
                "test@example.com",
                "wrong-password"
        );
    }


    @Test
    void shouldThrowConflictWhenEmailAlreadyExists() {

        // Arrange
        UserRequest user = new UserRequest();
        user.setEmail("test@example.com");
        user.setPassword("123456");

        when(keycloakAdminClient.userExistsByEmail("test@example.com"))
                .thenReturn(true);

        // Act & Assert
        assertThatThrownBy(() -> authService.createUser(user))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Email already exists");

        // بررسی می‌کنیم ساخت کاربر انجام نشده باشد
        verify(keycloakAdminClient, never())
                .createUser("test@example.com", "123456");
    }

    @Test
    void shouldCreateUserSuccessfully() {

        // Arrange
        UserRequest user = new UserRequest();
        user.setEmail("new@example.com");
        user.setPassword("123456");

        when(keycloakAdminClient.userExistsByEmail("new@example.com"))
                .thenReturn(false);

        // Act
        authService.createUser(user);

        // Assert
        verify(keycloakAdminClient)
                .userExistsByEmail("new@example.com");

        verify(keycloakAdminClient)
                .createUser("new@example.com", "123456");
    }


    @Test
    void shouldRefreshTokenSuccessfully() {

        // Arrange
        String refreshToken = "old-refresh-token";

        LoginResponse expectedResponse = new LoginResponse(
                "new-access-token",
                "new-refresh-token",
                300L
        );

        when(keycloakAdminClient.refreshToken(refreshToken))
                .thenReturn(expectedResponse);

        // Act
        LoginResponse result = authService.refreshToken(refreshToken);

        // Assert
        assertThat(result).isEqualTo(expectedResponse);

        verify(keycloakAdminClient).refreshToken(refreshToken);
    }


    @Test
    void shouldLogoutSuccessfully() {

        // Arrange
        String refreshToken = "test-refresh-token";

        // Act
        authService.logout(refreshToken);

        // Assert
        verify(keycloakAdminClient).logout(refreshToken);
    }


    @Test
    void shouldReturnAdminAccessToken() {

        // Arrange
        String expectedToken = "admin-access-token";

        when(keycloakAdminClient.getAdminAccessToken())
                .thenReturn(expectedToken);

        // Act
        String result = authService.testKeycloakConnection();

        // Assert
        assertThat(result).isEqualTo(expectedToken);

        verify(keycloakAdminClient).getAdminAccessToken();
    }

}
