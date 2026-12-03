package com.cartascol.shooting.adapter.in.web;

import com.cartascol.shooting.adapter.in.web.Dtos.Decision;
import com.cartascol.shooting.adapter.in.web.Dtos.PriseReponse;
import com.cartascol.shooting.adapter.in.web.Dtos.ValidationRequete;
import com.cartascol.shooting.application.port.in.ConsulterShootingUseCase;
import com.cartascol.shooting.application.port.in.ValiderPhotoUseCase;
import com.cartascol.shooting.domain.model.StatutPhoto;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** File de validation de l'opérateur. */
@RestController
@RequestMapping("/api/shooting/v1/prises")
public class PriseController {

    private final ConsulterShootingUseCase consulter;
    private final ValiderPhotoUseCase validation;

    public PriseController(ConsulterShootingUseCase consulter, ValiderPhotoUseCase validation) {
        this.consulter = consulter;
        this.validation = validation;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OPERATEUR', 'GESTIONNAIRE', 'ADMIN')")
    public List<PriseReponse> parStatut(@RequestParam(defaultValue = "A_VALIDER") StatutPhoto statut,
                                        @RequestParam(required = false) UUID classeId) {
        return consulter.prisesParStatut(statut, classeId).stream().map(PriseReponse::de).toList();
    }

    @PostMapping("/{id}/validation")
    @PreAuthorize("hasAnyRole('OPERATEUR', 'ADMIN')")
    public PriseReponse decider(@PathVariable UUID id, @Valid @RequestBody ValidationRequete r,
                                @AuthenticationPrincipal Jwt jwt) {
        var prise = r.decision() == Decision.VALIDER
                ? validation.valider(id, UUID.fromString(jwt.getSubject()))
                : validation.rejeter(id, r.motif());
        return PriseReponse.de(prise);
    }
}
