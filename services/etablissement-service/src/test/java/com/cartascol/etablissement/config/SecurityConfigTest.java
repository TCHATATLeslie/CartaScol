package com.cartascol.etablissement.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityConfigTest {

    private static Jwt.Builder jeton() {
        return Jwt.withTokenValue("t").header("alg", "none").subject("u");
    }

    @Test
    void convertitLesRolesDuRealmEnAutorites() {
        var jwt = jeton().claim("realm_access", Map.of("roles", List.of("OPERATEUR", "ADMIN"))).build();

        assertThat(SecurityConfig.rolesDuRealm(jwt))
                .extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("ROLE_OPERATEUR", "ROLE_ADMIN");
    }

    @Test
    void aucunRoleSiLeJetonNeContientPasRealmAccess() {
        assertThat(SecurityConfig.rolesDuRealm(jeton().claim("autre", "x").build())).isEmpty();
    }
}
