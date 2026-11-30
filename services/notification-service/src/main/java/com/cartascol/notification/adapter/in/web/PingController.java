package com.cartascol.notification.adapter.in.web;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Route de vérification du socle (itération 0). À supprimer quand les vraies routes existent. */
@RestController
public class PingController {

    @GetMapping("/api/notification/v1/ping")
    @PreAuthorize("isAuthenticated()")
    public Map<String, String> ping(@AuthenticationPrincipal Jwt jwt) {
        return Map.of("service", "notification-service", "utilisateur", jwt.getClaimAsString("preferred_username"));
    }
}
