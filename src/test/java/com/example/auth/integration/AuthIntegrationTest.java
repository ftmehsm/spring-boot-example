package com.example.auth.integration;

import com.example.auth.client.KeycloakAdminClient;
import com.example.auth.dto.LoginResponse;
import com.example.auth.services.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;


import org.springframework.http.MediaType;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


//این دو Annotation باعث می‌شن Spring تقریباً کل Application Context پروژه رو بالا بیاره و Controller و Service واقعی رو بسازه.
@SpringBootTest
@AutoConfigureMockMvc
class AuthIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private KeycloakAdminClient keycloakAdminClient;

    @Test
    void shouldCreateUserSuccessfully() throws Exception {

        when(keycloakAdminClient.userExistsByEmail("test@example.com"))
                .thenReturn(false);

        doNothing().when(keycloakAdminClient)
                .createUser(eq("test@example.com"), eq("12345678"));

        mockMvc.perform(post("/auth/create-user")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "email": "test@example.com",
                                "password": "12345678"
                            }
                            """))
                .andExpect(status().isCreated())
                .andExpect(content().string("User created successfully"));

        verify(keycloakAdminClient)
                .userExistsByEmail("test@example.com");

        verify(keycloakAdminClient)
                .createUser("test@example.com", "12345678");
    }

    @Test
    void shouldReturn409WhenEmailAlreadyExists() throws Exception {

        when(keycloakAdminClient.userExistsByEmail("test@example.com"))
                .thenReturn(true);

        mockMvc.perform(post("/auth/create-user")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "email": "test@example.com",
                                "password": "12345678"
                            }
                            """))
                .andExpect(status().isConflict());

        verify(keycloakAdminClient)
                .userExistsByEmail("test@example.com");

        verify(keycloakAdminClient, never())
                .createUser(anyString(), anyString());
    }

    @Test
    void shouldReturn400WhenEmailIsInvalid() throws Exception {

        mockMvc.perform(post("/auth/create-user")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "email": "not-an-email",
                                "password": "12345678"
                            }
                            """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(keycloakAdminClient);
    }

    @Test
    void shouldReturn400WhenPasswordIsMissing() throws Exception {

        mockMvc.perform(post("/auth/create-user")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "email": "test@example.com"
                            }
                            """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(keycloakAdminClient);
    }

    @Test
    void shouldReturn503WhenKeycloakIsUnavailable() throws Exception {

        when(keycloakAdminClient.userExistsByEmail("test@example.com"))
                .thenReturn(false);

        doThrow(new ResourceAccessException("Keycloak is unavailable"))
                .when(keycloakAdminClient)
                .createUser("test@example.com", "12345678");

        mockMvc.perform(post("/auth/create-user")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "email": "test@example.com",
                                "password": "12345678"
                            }
                            """))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.message")
                        .value("Authentication service is temporarily unavailable"));

        verify(keycloakAdminClient).userExistsByEmail("test@example.com");

        verify(keycloakAdminClient)
                .createUser("test@example.com", "12345678");
    }

    @Test
    void shouldLoginSuccessfully() throws Exception {

        LoginResponse loginResponse = new LoginResponse(
                "access-token-123",
                "refresh-token-456",
                300L
        );

        when(keycloakAdminClient.login("test@example.com", "12345678"))
                .thenReturn(loginResponse);

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "email": "test@example.com",
                                "password": "12345678"
                            }
                            """))
                .andExpect(status().isOk())
                .andExpect(header().exists(HttpHeaders.SET_COOKIE));

        verify(keycloakAdminClient)
                .login("test@example.com", "12345678");
    }

    @Test
    void shouldReturnAccessAndRefreshCookiesAfterLogin() throws Exception {

        LoginResponse loginResponse = new LoginResponse(
                "access-token-123",
                "refresh-token-456",
                300L
        );

        when(keycloakAdminClient.login("test@example.com", "12345678"))
                .thenReturn(loginResponse);

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "email": "test@example.com",
                                "password": "12345678"
                            }
                            """))
                .andExpect(status().isOk())
                .andExpect(header().stringValues(
                        HttpHeaders.SET_COOKIE,
                        org.hamcrest.Matchers.containsInAnyOrder(
                                org.hamcrest.Matchers.allOf(
                                        org.hamcrest.Matchers.containsString(
                                                "accessToken=access-token-123"
                                        ),
                                        org.hamcrest.Matchers.containsString("HttpOnly"),
                                        org.hamcrest.Matchers.containsString("Max-Age=300")
                                ),
                                org.hamcrest.Matchers.allOf(
                                        org.hamcrest.Matchers.containsString(
                                                "refreshToken=refresh-token-456"
                                        ),
                                        org.hamcrest.Matchers.containsString("HttpOnly"),
                                        org.hamcrest.Matchers.containsString("Max-Age=604800")
                                )
                        )
                ));

        verify(keycloakAdminClient)
                .login("test@example.com", "12345678");
    }

    @Test
    void shouldRefreshTokenSuccessfully() throws Exception {

        LoginResponse loginResponse = new LoginResponse(
                "new-access-token",
                "new-refresh-token",
                600L
        );

        when(keycloakAdminClient.refreshToken("old-refresh-token"))
                .thenReturn(loginResponse);

        mockMvc.perform(post("/auth/refresh-token")
                        .cookie(new jakarta.servlet.http.Cookie(
                                "refreshToken",
                                "old-refresh-token"
                        )))
                .andExpect(status().isOk())
                .andExpect(header().stringValues(
                        HttpHeaders.SET_COOKIE,
                        org.hamcrest.Matchers.containsInAnyOrder(
                                org.hamcrest.Matchers.allOf(
                                        org.hamcrest.Matchers.containsString(
                                                "accessToken=new-access-token"
                                        ),
                                        org.hamcrest.Matchers.containsString("HttpOnly"),
                                        org.hamcrest.Matchers.containsString("Max-Age=600")
                                ),
                                org.hamcrest.Matchers.allOf(
                                        org.hamcrest.Matchers.containsString(
                                                "refreshToken=new-refresh-token"
                                        ),
                                        org.hamcrest.Matchers.containsString("HttpOnly"),
                                        org.hamcrest.Matchers.containsString("Max-Age=604800")
                                )
                        )
                ));

        verify(keycloakAdminClient).refreshToken("old-refresh-token");
    }

    @Test
    void shouldReturn400WhenRefreshTokenCookieIsMissing() throws Exception {

        mockMvc.perform(post("/auth/refresh-token"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(keycloakAdminClient);
    }

    @Test
    void shouldReturn400WhenRefreshTokenIsInvalid() throws Exception {

        when(keycloakAdminClient.refreshToken("invalid-refresh-token"))
                .thenThrow(HttpClientErrorException.create(
                        HttpStatus.BAD_REQUEST,
                        "Bad Request",
                        HttpHeaders.EMPTY,
                        """
                        {"error":"invalid_grant"}
                        """.getBytes(),
                        null
                ));

        mockMvc.perform(post("/auth/refresh-token")
                        .cookie(new jakarta.servlet.http.Cookie(
                                "refreshToken",
                                "invalid-refresh-token"
                        )))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("Keycloak request failed"))
                .andExpect(jsonPath("$.message")
                        .value("Refresh token is invalid or expired"));

        verify(keycloakAdminClient)
                .refreshToken("invalid-refresh-token");
    }

    @Test
    void shouldLogoutSuccessfully() throws Exception {

        mockMvc.perform(post("/auth/logout")
                        .cookie(new jakarta.servlet.http.Cookie(
                                "refreshToken",
                                "valid-refresh-token"
                        )))
                .andExpect(status().isNoContent())
                .andExpect(header().stringValues(
                        HttpHeaders.SET_COOKIE,
                        org.hamcrest.Matchers.containsInAnyOrder(
                                org.hamcrest.Matchers.allOf(
                                        org.hamcrest.Matchers.containsString("accessToken="),
                                        org.hamcrest.Matchers.containsString("HttpOnly"),
                                        org.hamcrest.Matchers.containsString("Max-Age=0")
                                ),
                                org.hamcrest.Matchers.allOf(
                                        org.hamcrest.Matchers.containsString("refreshToken="),
                                        org.hamcrest.Matchers.containsString("HttpOnly"),
                                        org.hamcrest.Matchers.containsString("Max-Age=0")
                                )
                        )
                ));

        verify(keycloakAdminClient).logout("valid-refresh-token");
    }
}