package com.cartascol.impression.adapter.in.web;

import com.cartascol.impression.adapter.in.web.Dtos.ChangementRequete;
import com.cartascol.impression.adapter.in.web.Dtos.LigneHistorique;
import com.cartascol.impression.adapter.in.web.Dtos.OrdreDetailReponse;
import com.cartascol.impression.adapter.in.web.Dtos.OrdreReponse;
import com.cartascol.impression.application.port.in.ChangerStatutUseCase;
import com.cartascol.impression.application.port.in.ConsulterOrdresUseCase;
import com.cartascol.impression.domain.model.StatutOrdre;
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

@RestController
@RequestMapping("/api/impression/v1/ordres")
public class OrdreController {

    private final ConsulterOrdresUseCase consultation;
    private final ChangerStatutUseCase changement;

    public OrdreController(ConsulterOrdresUseCase consultation, ChangerStatutUseCase changement) {
        this.consultation = consultation;
        this.changement = changement;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('IMPRIMEUR', 'GESTIONNAIRE', 'ADMIN')")
    public List<OrdreReponse> lister(@RequestParam(required = false) StatutOrdre statut,
                                     @RequestParam(required = false) UUID etablissementId) {
        return consultation.lister(statut, etablissementId).stream().map(OrdreReponse::de).toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('IMPRIMEUR', 'GESTIONNAIRE', 'ADMIN')")
    public OrdreDetailReponse ordre(@PathVariable UUID id) {
        var detail = consultation.trouver(id);
        return new OrdreDetailReponse(OrdreReponse.de(detail.ordre()),
                detail.historique().stream().map(LigneHistorique::de).toList());
    }

    /** L'imprimeur fait avancer l'ordre : EN_COURS, IMPRIME, LIVRE, ou ANOMALIE avec un commentaire. */
    @PostMapping("/{id}/statut")
    @PreAuthorize("hasAnyRole('IMPRIMEUR', 'ADMIN')")
    public OrdreReponse changerStatut(@PathVariable UUID id, @Valid @RequestBody ChangementRequete r,
                                      @AuthenticationPrincipal Jwt jwt) {
        return OrdreReponse.de(changement.changer(id, r.statut(), UUID.fromString(jwt.getSubject()), r.commentaire()));
    }
}
