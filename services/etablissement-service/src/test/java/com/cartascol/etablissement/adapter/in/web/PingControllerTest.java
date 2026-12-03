package com.cartascol.etablissement.adapter.in.web;

import com.cartascol.etablissement.adapter.in.PingController;
import com.cartascol.etablissement.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = PingController.class, properties = "spring.cloud.config.enabled=false")
@Import(SecurityConfig.class)
class PingControllerTest {

    @Autowired
    MockMvc mvc;

    @MockBean
    JwtDecoder jwtDecoder;

    @Test
    void ping_refuseSansJeton() throws Exception {
        mvc.perform(get("/api/etablissement/v1/ping"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void ping_repondAvecUnJetonValide() throws Exception {
        mvc.perform(get("/api/etablissement/v1/ping")
                        .with(jwt().jwt(j -> j.claim("preferred_username", "testeur"))
                                .authorities(new SimpleGrantedAuthority("ROLE_GESTIONNAIRE"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("etablissement-service"))
                .andExpect(jsonPath("$.utilisateur").value("testeur"));
    }

    @Test
    void ping_refuseUnUtilisateurSansLeBonRole() throws Exception {
        mvc.perform(get("/api/etablissement/v1/ping")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_PHOTOGRAPHE"))))
                .andExpect(status().isForbidden());
    }
}
