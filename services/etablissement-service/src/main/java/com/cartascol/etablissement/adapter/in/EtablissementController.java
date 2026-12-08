package com.cartascol.etablissement.adapter.in;

import com.cartascol.etablissement.adapter.in.Dtos.ClasseReponse;
import com.cartascol.etablissement.adapter.in.Dtos.CreerEtablissementRequete;
import com.cartascol.etablissement.adapter.in.Dtos.EleveReponse;
import com.cartascol.etablissement.adapter.in.Dtos.EtablissementReponse;
import com.cartascol.etablissement.adapter.in.Dtos.PageReponse;
import com.cartascol.etablissement.application.port.in.ConsulterEtablissementsUseCase;
import com.cartascol.etablissement.application.port.in.CreerEtablissementUseCase;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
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
@RequestMapping("/api/etablissement/v1")
public class EtablissementController {

    private final CreerEtablissementUseCase creer;
    private final ConsulterEtablissementsUseCase consulter;

    public EtablissementController(CreerEtablissementUseCase creer, ConsulterEtablissementsUseCase consulter) {
        this.creer = creer;
        this.consulter = consulter;
    }

    @PostMapping("/etablissements")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public EtablissementReponse creer(@Valid @RequestBody CreerEtablissementRequete requete) {
        return EtablissementReponse.de(creer.creer(requete.nom(), requete.codeUai(), requete.adresse()));
    }

    @GetMapping("/etablissements")
    @PreAuthorize("hasAnyRole('ADMIN', 'GESTIONNAIRE')")
    public List<EtablissementReponse> lister() {
        return consulter.lister().stream().map(EtablissementReponse::de).toList();
    }

    @GetMapping("/etablissements/{id}/classes")
    @PreAuthorize("hasAnyRole('ADMIN', 'GESTIONNAIRE', 'PHOTOGRAPHE', 'OPERATEUR')")
    public List<ClasseReponse> classes(@PathVariable UUID id) {
        return consulter.classesDe(id).stream().map(ClasseReponse::de).toList();
    }

    @GetMapping("/classes/{id}/eleves")
    @PreAuthorize("hasAnyRole('ADMIN', 'GESTIONNAIRE', 'PHOTOGRAPHE', 'OPERATEUR')")
    public PageReponse<EleveReponse> eleves(@PathVariable UUID id,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "50") int taille) {
        return PageReponse.de(consulter.elevesDe(id, page, taille));
    }
}
