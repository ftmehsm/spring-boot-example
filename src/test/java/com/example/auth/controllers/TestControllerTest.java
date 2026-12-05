package com.example.auth.controllers;

import com.example.auth.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.springframework.context.annotation.Import;

import com.example.auth.security.CookieBearerTokenResolver;
import com.example.auth.security.KeycloakRoleConverter;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.security.core.userdetails.UserDetailsService;

@WebMvcTest(TestController.class)
@Import(SecurityConfig.class)
class TestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CookieBearerTokenResolver cookieBearerTokenResolver;

    @MockitoBean
    private KeycloakRoleConverter keycloakRoleConverter;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private PasswordEncoder passwordEncoder;

    @Test
    void shouldAllowAdminToAccessAdminEndpoint() throws Exception {

        mockMvc.perform(get("/test/admin")
                //یک کاربر احراز هویت‌شده با JWT و نقش ROLE_ADMIN برای تست شبیه‌سازی می‌کند.
                        .with(jwt().authorities(
                                () -> "ROLE_ADMIN"
                        )))
                .andExpect(status().isOk())
                .andExpect(content().string("Welcome Admin!"));
    }

    @Test
    void shouldDenyUserAccessToAdminEndpoint() throws Exception {

        mockMvc.perform(get("/test/admin")
                        .with(jwt().authorities(
                                () -> "ROLE_USER"
                        )))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldReturnCurrentUserInfo() throws Exception {

        mockMvc.perform(get("/test/me")
                        .with(jwt().jwt(jwt -> jwt
                                .subject("user-123")
                                .claim("preferred_username", "testuser")
                                .claim("email", "test@example.com")
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value("user-123"))
                .andExpect(jsonPath("$.username").value("testuser"))
                .andExpect(jsonPath("$.email").value("test@example.com"));
    }
}