
package com.example.auth.controllers;

import com.example.auth.dto.LoginResponse;
import com.example.auth.services.AuthService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.mockito.Mockito.*;
import org.springframework.http.MediaType;
import com.example.auth.dto.UserRequest;
import org.springframework.web.server.ResponseStatusException;

@WebMvcTest(
        controllers = AuthController.class,
        excludeAutoConfiguration = {
                org.springframework.boot.security.oauth2.server.resource.autoconfigure.OAuth2ResourceServerAutoConfiguration.class,
                org.springframework.boot.security.oauth2.server.resource.autoconfigure.web.OAuth2ResourceServerWebSecurityAutoConfiguration.class
        }
)
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @Test
    void shouldReturn200WhenKeycloakConnectionIsSuccessful()
            throws Exception {

        // Arrange
        when(authService.testKeycloakConnection())
                .thenReturn("admin-access-token");

        // Act & Assert
        mockMvc.perform(get("/auth/test-connection"))
                .andExpect(status().isOk())
                .andExpect(content().string("admin-access-token"));

        verify(authService).testKeycloakConnection();
    }
    @Test
    void shouldReturn500WhenKeycloakConnectionFails() throws Exception {

        when(authService.testKeycloakConnection())
                .thenReturn(null);

        mockMvc.perform(get("/auth/test-connection"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().string("Keycloak connection failed"));

        verify(authService).testKeycloakConnection();
    }

    @Test
    void shouldCreateUserSuccessfully() throws Exception {

        String requestBody = """
            {
                "email": "test@example.com",
                "password": "12345678"
            }
            """;

        mockMvc.perform(post("/auth/create-user")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(content().string("User created successfully"));

        verify(authService).createUser(any(UserRequest.class));
    }

    @Test
    void shouldReturn409WhenEmailAlreadyExists() throws Exception {

        String requestBody = """
            {
                "email": "test@example.com",
                "password": "12345678"
            }
            """;

        //هر وقت Controller متد createUser را صدا زد، وانمود کن ایمیل تکراری است و خطای 409 بده.
        doThrow(new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Email already exists"
        )).when(authService).createUser(any(UserRequest.class));

        mockMvc.perform(post("/auth/create-user")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isConflict());

        //یعنی بررسی کن که Controller واقعاً متد createUser را روی سرویس صدا زده باشد.
        verify(authService).createUser(any(UserRequest.class));
    }

    @Test
    void shouldReturn400WhenEmailIsInvalid() throws Exception {

        String requestBody = """
            {
                "email": "invalid-email",
                "password": "12345678"
            }
            """;

        mockMvc.perform(post("/auth/create-user")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }

    @Test
    void shouldLoginSuccessfully() throws Exception {

        String requestBody = """
            {
                "email": "test@example.com",
                "password": "12345678"
            }
            """;

        LoginResponse loginResponse = new LoginResponse(
                "access-token",
                "refresh-token",
                300L
        );

        when(authService.loginUser(any(UserRequest.class)))
                .thenReturn(loginResponse);

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(header().exists("Set-Cookie"))
                .andExpect(header().stringValues(
                        "Set-Cookie",
                        org.hamcrest.Matchers.hasItem(
                                org.hamcrest.Matchers.containsString("accessToken")
                        )
                ));

        verify(authService).loginUser(any(UserRequest.class));
    }

    @Test
    void shouldReturn401WhenLoginFails() throws Exception {

        String requestBody = """
            {
                "email": "test@example.com",
                "password": "wrong-password"
            }
            """;

        when(authService.loginUser(any(UserRequest.class)))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Invalid credentials"
                ));

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isUnauthorized());

        verify(authService).loginUser(any(UserRequest.class));
    }

    @Test
    void shouldRefreshTokenSuccessfully() throws Exception {

        LoginResponse response = new LoginResponse(
                "new-access-token",
                "new-refresh-token",
                300L
        );

        when(authService.refreshToken("old-refresh-token"))
                .thenReturn(response);

        mockMvc.perform(post("/auth/refresh-token")
                        .cookie(new Cookie("refreshToken", "old-refresh-token")))
                .andExpect(status().isOk())
                .andExpect(header().exists("Set-Cookie"));

        verify(authService).refreshToken("old-refresh-token");
    }

    @Test
    void shouldLogoutSuccessfully() throws Exception {

        mockMvc.perform(post("/auth/logout")
                        .cookie(new Cookie("refreshToken", "old-refresh-token")))
                .andExpect(status().isNoContent())
                .andExpect(header().exists("Set-Cookie"))
                .andExpect(header().stringValues(
                        "Set-Cookie",
                        org.hamcrest.Matchers.hasItem(
                                org.hamcrest.Matchers.containsString("Max-Age=0")
                        )
                ));

        verify(authService).logout("old-refresh-token");
    }

    @Test
    void shouldLogoutSuccessfullyWhenRefreshTokenIsMissing() throws Exception {

        mockMvc.perform(post("/auth/logout"))
                .andExpect(status().isNoContent())
                .andExpect(header().exists("Set-Cookie"))
                .andExpect(header().stringValues(
                        "Set-Cookie",
                        org.hamcrest.Matchers.hasItem(
                                org.hamcrest.Matchers.containsString("Max-Age=0")
                        )
                ));

        verifyNoInteractions(authService);
    }

    @Test
    void shouldLogoutSuccessfullyWhenRefreshTokenIsBlank() throws Exception {

        mockMvc.perform(post("/auth/logout")
                        .cookie(new Cookie("refreshToken", "   ")))
                .andExpect(status().isNoContent())
                .andExpect(header().exists("Set-Cookie"));

        verifyNoInteractions(authService);
    }
}
