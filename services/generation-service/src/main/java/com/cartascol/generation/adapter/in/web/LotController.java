package com.cartascol.generation.adapter.in.web;

import com.cartascol.generation.adapter.in.web.Dtos.DemandeLotRequete;
import com.cartascol.generation.adapter.in.web.Dtos.LotReponse;
import com.cartascol.generation.application.port.in.ConsulterLotsUseCase;
import com.cartascol.generation.application.port.in.DemanderLotUseCase;
import com.cartascol.generation.domain.model.FormatLot;
import com.cartascol.generation.domain.model.Lot;
import jakarta.validation.Valid;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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
@RequestMapping("/api/generation/v1/lots")
public class LotController {

    private final DemanderLotUseCase demande;
    private final ConsulterLotsUseCase consultation;

    public LotController(DemanderLotUseCase demande, ConsulterLotsUseCase consultation) {
        this.demande = demande;
        this.consultation = consultation;
    }

    /** Réponse 202 : le lot est accepté, les cartes sont produites en arrière-plan. */
    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    @PreAuthorize("hasAnyRole('GESTIONNAIRE', 'ADMIN')")
    public LotReponse demander(@Valid @RequestBody DemandeLotRequete r, @AuthenticationPrincipal Jwt jwt) {
        return LotReponse.de(demande.demander(r.etablissementId(), r.nomEtablissement(), r.classeIds(),
                r.anneeScolaire(), r.format(), UUID.fromString(jwt.getSubject())));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('GESTIONNAIRE', 'IMPRIMEUR', 'ADMIN')")
    public List<LotReponse> lister(@RequestParam UUID etablissementId) {
        return consultation.deLEtablissement(etablissementId).stream().map(LotReponse::de).toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('GESTIONNAIRE', 'IMPRIMEUR', 'ADMIN')")
    public LotReponse lot(@PathVariable UUID id) {
        return LotReponse.de(consultation.trouver(id));
    }

    /** Téléchargement du PDF ou du ZIP, lu en flux depuis le stockage (pas tout en mémoire). */
    @GetMapping("/{id}/fichier")
    @PreAuthorize("hasAnyRole('GESTIONNAIRE', 'IMPRIMEUR', 'ADMIN')")
    public ResponseEntity<InputStreamResource> fichier(@PathVariable UUID id) {
        Lot lot = consultation.trouver(id);
        var flux = new InputStreamResource(consultation.fichier(id));
        String nom = "cartes-" + id + "." + lot.getFormat().extension();
        MediaType type = lot.getFormat() == FormatLot.PDF ? MediaType.APPLICATION_PDF
                : MediaType.parseMediaType(lot.getFormat().typeMime());
        return ResponseEntity.ok()
                .contentType(type)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(nom).build().toString())
                .body(flux);
    }
}
