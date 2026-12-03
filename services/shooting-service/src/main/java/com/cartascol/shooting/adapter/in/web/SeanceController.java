package com.cartascol.shooting.adapter.in.web;

import com.cartascol.shooting.adapter.in.web.Dtos.AvancementReponse;
import com.cartascol.shooting.adapter.in.web.Dtos.PlanifierSeanceRequete;
import com.cartascol.shooting.adapter.in.web.Dtos.PriseReponse;
import com.cartascol.shooting.adapter.in.web.Dtos.SeanceReponse;
import com.cartascol.shooting.application.port.in.ConsulterShootingUseCase;
import com.cartascol.shooting.application.port.in.PlanifierSeanceUseCase;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/shooting/v1")
public class SeanceController {

    private final PlanifierSeanceUseCase planifier;
    private final ConsulterShootingUseCase consulter;

    public SeanceController(PlanifierSeanceUseCase planifier, ConsulterShootingUseCase consulter) {
        this.planifier = planifier;
        this.consulter = consulter;
    }

    @PostMapping("/seances")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('GESTIONNAIRE', 'ADMIN')")
    public SeanceReponse planifier(@Valid @RequestBody PlanifierSeanceRequete r) {
        return SeanceReponse.de(planifier.planifier(r.etablissementId(), r.classeId(), r.photographeId(), r.datePrevue()));
    }

    /** Sans paramètre : les séances de l'utilisateur connecté (l'appli Flutter du photographe). */
    @GetMapping("/seances")
    @PreAuthorize("hasAnyRole('PHOTOGRAPHE', 'GESTIONNAIRE', 'ADMIN')")
    public List<SeanceReponse> seances(@RequestParam(required = false) UUID photographeId,
                                       @AuthenticationPrincipal Jwt jwt) {
        UUID qui = photographeId != null ? photographeId : UUID.fromString(jwt.getSubject());
        return consulter.seancesDuPhotographe(qui).stream().map(SeanceReponse::de).toList();
    }

    @GetMapping("/seances/{id}/prises")
    @PreAuthorize("hasAnyRole('PHOTOGRAPHE', 'GESTIONNAIRE', 'ADMIN')")
    public List<PriseReponse> prisesDeLaSeance(@PathVariable UUID id) {
        return consulter.prisesDeLaSeance(id).stream().map(PriseReponse::de).toList();
    }

    @GetMapping("/classes/{id}/avancement")
    @PreAuthorize("isAuthenticated()")
    public AvancementReponse avancement(@PathVariable UUID id) {
        return AvancementReponse.de(consulter.avancement(id));
    }
}
