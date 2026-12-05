
package com.example.auth.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class KeycloakRoleConverterTest {

    private final KeycloakRoleConverter converter =
            new KeycloakRoleConverter();

    @Test
    void shouldConvertRealmRolesToAuthorities() {

        // Arrange: آماده‌سازی اطلاعات ورودی
        Map<String, Object> realmAccess = Map.of(
                "roles", List.of("USER", "ADMIN")
        );

        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .claim("realm_access", realmAccess)
                .build();

        // Act: اجرای متدی که می‌خواهیم تست کنیم
        Collection<GrantedAuthority> authorities =
                converter.convert(jwt);

        // Assert: بررسی نتیجه
        assertThat(authorities)
                .extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder(
                        "ROLE_USER",
                        "ROLE_ADMIN"
                );
    }


    @Test
    void shouldReturnEmptyAuthoritiesWhenRealmAccessIsMissing() {

        // Arrange
        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .claim("sub", "test-user")
                .build();

        // Act
        Collection<GrantedAuthority> authorities =
                converter.convert(jwt);

        // Assert
        assertThat(authorities).isEmpty();
    }

}
