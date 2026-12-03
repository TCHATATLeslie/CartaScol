package com.cartascol.impression.adapter.in.web;

import com.cartascol.impression.application.port.in.ChangerStatutUseCase;
import com.cartascol.impression.application.port.in.ConsulterOrdresUseCase;
import com.cartascol.impression.config.SecurityConfig;
import com.cartascol.impression.domain.exception.DonneeInvalideException;
import com.cartascol.impression.domain.exception.RessourceIntrouvableException;
import com.cartascol.impression.domain.exception.TransitionInterditeException;
import com.cartascol.impression.domain.model.OrdreImpression;
import com.cartascol.impression.domain.model.StatutOrdre;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = OrdreController.class, properties = "spring.cloud.config.enabled=false")
@Import(SecurityConfig.class)
class OrdreControllerTest {

    private static final String BASE = "/api/impression/v1/ordres";

    @Autowired MockMvc mvc;
    @MockBean JwtDecoder jwtDecoder;
    @MockBean ConsulterOrdresUseCase consultation;
    @MockBean ChangerStatutUseCase changement;

    private final UUID imprimeur = UUID.randomUUID();
    private final Instant t0 = Instant.parse("2026-12-03T11:00:00Z");

    private RequestPostProcessor role(String role) {
        return jwt().jwt(j -> j.subject(imprimeur.toString())).authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private OrdreImpression ordre() {
        return OrdreImpression.pourLot(UUID.randomUUID(), UUID.randomUUID(), 30, "k", t0);
    }

    @Test
    void lImprimeurVoitSaFileDeTravail() throws Exception {
        OrdreImpression o = ordre();
        when(consultation.lister(StatutOrdre.A_IMPRIMER, null)).thenReturn(List.of(o));

        mvc.perform(get(BASE).param("statut", "A_IMPRIMER").with(role("IMPRIMEUR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].lotId").value(o.getLotId().toString()))
                .andExpect(jsonPath("$[0].statutsPossibles[0]").value("EN_COURS"));
    }

    @Test
    void sansFiltreToutEstListe() throws Exception {
        when(consultation.lister(null, null)).thenReturn(List.of());

        mvc.perform(get(BASE).with(role("GESTIONNAIRE"))).andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void renvoie400PourUnStatutInconnu() throws Exception {
        mvc.perform(get(BASE).param("statut", "PERDU").with(role("IMPRIMEUR"))).andExpect(status().isBadRequest());
    }

    @Test
    void unPhotographeNAPasAccesAuxOrdres() throws Exception {
        mvc.perform(get(BASE).with(role("PHOTOGRAPHE"))).andExpect(status().isForbidden());
    }

    @Test
    void donneLOrdreAvecSonHistorique() throws Exception {
        OrdreImpression o = ordre();
        when(consultation.trouver(o.getId()))
                .thenReturn(new ConsulterOrdresUseCase.OrdreAvecHistorique(o, List.of(o.creation())));

        mvc.perform(get(BASE + "/" + o.getId()).with(role("IMPRIMEUR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ordre.statut").value("A_IMPRIMER"))
                .andExpect(jsonPath("$.historique[0].nouveau").value("A_IMPRIMER"))
                .andExpect(jsonPath("$.historique[0].commentaire").value("lot généré"));
    }

    @Test
    void renvoie404PourUnOrdreInconnu() throws Exception {
        when(consultation.trouver(any())).thenThrow(new RessourceIntrouvableException("introuvable"));

        mvc.perform(get(BASE + "/" + UUID.randomUUID()).with(role("IMPRIMEUR"))).andExpect(status().isNotFound());
    }

    @Test
    void lImprimeurPrendEnChargeUnOrdre() throws Exception {
        OrdreImpression o = ordre();
        o.changerStatut(StatutOrdre.EN_COURS, imprimeur, null, t0);
        when(changement.changer(o.getId(), StatutOrdre.EN_COURS, imprimeur, null)).thenReturn(o);

        mvc.perform(post(BASE + "/" + o.getId() + "/statut").with(role("IMPRIMEUR"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"statut\":\"EN_COURS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("EN_COURS"))
                .andExpect(jsonPath("$.imprimeurId").value(imprimeur.toString()));
    }

    @Test
    void refuseUnChangementSansStatut() throws Exception {
        mvc.perform(post(BASE + "/" + UUID.randomUUID() + "/statut").with(role("IMPRIMEUR"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.champ").value("statut"));
        verifyNoInteractions(changement);
    }

    @Test
    void renvoie400PourUneAnomalieSansCommentaire() throws Exception {
        when(changement.changer(any(), any(), any(), any()))
                .thenThrow(new DonneeInvalideException("commentaire", "décrire l'anomalie"));

        mvc.perform(post(BASE + "/" + UUID.randomUUID() + "/statut").with(role("IMPRIMEUR"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"statut\":\"ANOMALIE\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.champ").value("commentaire"));
    }

    @Test
    void renvoie409PourUneEtapeSautee() throws Exception {
        when(changement.changer(any(), any(), any(), any())).thenThrow(new TransitionInterditeException("interdit"));

        mvc.perform(post(BASE + "/" + UUID.randomUUID() + "/statut").with(role("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"statut\":\"LIVRE\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void renvoie409SiDeuxImprimeursChangentLeMemeOrdre() throws Exception {
        when(changement.changer(any(), any(), any(), any()))
                .thenThrow(new ObjectOptimisticLockingFailureException(OrdreImpression.class, UUID.randomUUID()));

        mvc.perform(post(BASE + "/" + UUID.randomUUID() + "/statut").with(role("IMPRIMEUR"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"statut\":\"EN_COURS\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void unGestionnaireNeChangePasLeStatut() throws Exception {
        mvc.perform(post(BASE + "/" + UUID.randomUUID() + "/statut").with(role("GESTIONNAIRE"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"statut\":\"EN_COURS\"}"))
                .andExpect(status().isForbidden());
    }
}
