package com.cartascol.generation.adapter.in.web;

import com.cartascol.generation.application.port.in.ConsulterLotsUseCase;
import com.cartascol.generation.application.port.in.DemanderLotUseCase;
import com.cartascol.generation.config.SecurityConfig;
import com.cartascol.generation.domain.exception.DonneeInvalideException;
import com.cartascol.generation.domain.exception.RessourceIntrouvableException;
import com.cartascol.generation.domain.exception.TransitionInterditeException;
import com.cartascol.generation.domain.model.FormatLot;
import com.cartascol.generation.domain.model.Lot;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = LotController.class, properties = "spring.cloud.config.enabled=false")
@Import(SecurityConfig.class)
class LotControllerTest {

    private static final String BASE = "/api/generation/v1/lots";

    @Autowired MockMvc mvc;
    @MockBean JwtDecoder jwtDecoder;
    @MockBean DemanderLotUseCase demande;
    @MockBean ConsulterLotsUseCase consultation;

    private final UUID etab = UUID.randomUUID();
    private final UUID classe = UUID.randomUUID();
    private final UUID gestionnaire = UUID.randomUUID();

    private RequestPostProcessor role(String role) {
        return jwt().jwt(j -> j.subject(gestionnaire.toString())).authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private Lot lot(FormatLot format) {
        return Lot.demander(etab, "Lycée de Douala", Set.of(classe), format, 30, gestionnaire, Instant.now());
    }

    private String corps(String format) {
        return "{\"etablissementId\":\"" + etab + "\",\"nomEtablissement\":\"Lycée de Douala\",\"classeIds\":[\""
                + classe + "\"],\"anneeScolaire\":\"2026-2027\",\"format\":\"" + format + "\"}";
    }

    @Test
    void unGestionnaireDemandeUnLotEtRecoit202() throws Exception {
        when(demande.demander(etab, "Lycée de Douala", Set.of(classe), "2026-2027", FormatLot.PDF, gestionnaire))
                .thenReturn(lot(FormatLot.PDF));

        mvc.perform(post(BASE).with(role("GESTIONNAIRE")).contentType(MediaType.APPLICATION_JSON).content(corps("PDF")))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.statut").value("EN_ATTENTE"))
                .andExpect(jsonPath("$.nbCartes").value(30))
                .andExpect(jsonPath("$.pourcentage").value(0));
    }

    @Test
    void unImprimeurNePeutPasDemanderDeLot() throws Exception {
        mvc.perform(post(BASE).with(role("IMPRIMEUR")).contentType(MediaType.APPLICATION_JSON).content(corps("PDF")))
                .andExpect(status().isForbidden());
        verifyNoInteractions(demande);
    }

    @Test
    void refuseUneDemandeSansClasse() throws Exception {
        mvc.perform(post(BASE).with(role("ADMIN")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"etablissementId\":\"" + etab + "\",\"nomEtablissement\":\"L\",\"classeIds\":[],"
                                + "\"anneeScolaire\":\"2026-2027\",\"format\":\"PDF\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.champ").value("classeIds"));
    }

    @Test
    void refuseUnFormatInconnu() throws Exception {
        mvc.perform(post(BASE).with(role("ADMIN")).contentType(MediaType.APPLICATION_JSON).content(corps("DOCX")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void renvoie400QuandAucunEleveNEstPret() throws Exception {
        when(demande.demander(any(), any(), any(), any(), any(), any()))
                .thenThrow(new DonneeInvalideException("classeIds", "aucun élève de ces classes n'a de photo validée"));

        mvc.perform(post(BASE).with(role("ADMIN")).contentType(MediaType.APPLICATION_JSON).content(corps("PNG")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.champ").value("classeIds"));
    }

    @Test
    void listeLesLotsDUnEtablissement() throws Exception {
        when(consultation.deLEtablissement(etab)).thenReturn(List.of(lot(FormatLot.PNG)));

        mvc.perform(get(BASE).param("etablissementId", etab.toString()).with(role("IMPRIMEUR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].format").value("PNG"));
    }

    @Test
    void renvoie400SansEtablissement() throws Exception {
        mvc.perform(get(BASE).with(role("IMPRIMEUR"))).andExpect(status().isBadRequest());
    }

    @Test
    void donneLaProgressionDUnLot() throws Exception {
        Lot l = lot(FormatLot.PDF);
        l.demarrer();
        l.carteTraitee();
        when(consultation.trouver(l.getId())).thenReturn(l);

        mvc.perform(get(BASE + "/" + l.getId()).with(role("GESTIONNAIRE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("EN_COURS"))
                .andExpect(jsonPath("$.nbCartesTraitees").value(1))
                .andExpect(jsonPath("$.pourcentage").value(3));
    }

    @Test
    void telechargeLePdfDuLot() throws Exception {
        Lot l = lot(FormatLot.PDF);
        when(consultation.trouver(l.getId())).thenReturn(l);
        when(consultation.fichier(l.getId())).thenReturn(new ByteArrayInputStream(new byte[]{37, 80}));

        mvc.perform(get(BASE + "/" + l.getId() + "/fichier").with(role("IMPRIMEUR")))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"cartes-" + l.getId() + ".pdf\""))
                .andExpect(content().bytes(new byte[]{37, 80}));
    }

    @Test
    void telechargeLeZipDuLot() throws Exception {
        Lot l = lot(FormatLot.PNG);
        when(consultation.trouver(l.getId())).thenReturn(l);
        when(consultation.fichier(eq(l.getId()))).thenReturn(new ByteArrayInputStream(new byte[]{1}));

        mvc.perform(get(BASE + "/" + l.getId() + "/fichier").with(role("ADMIN")))
                .andExpect(content().contentType("application/zip"));
    }

    @Test
    void renvoie404TantQueLeLotNEstPasGenere() throws Exception {
        Lot l = lot(FormatLot.PDF);
        when(consultation.trouver(l.getId())).thenReturn(l);
        when(consultation.fichier(l.getId())).thenThrow(new RessourceIntrouvableException("pas encore généré"));

        mvc.perform(get(BASE + "/" + l.getId() + "/fichier").with(role("IMPRIMEUR")))
                .andExpect(status().isNotFound());
    }

    @Test
    void renvoie409PourUneTransitionInterdite() throws Exception {
        when(consultation.trouver(any())).thenThrow(new TransitionInterditeException("x"));

        mvc.perform(get(BASE + "/" + UUID.randomUUID()).with(role("ADMIN"))).andExpect(status().isConflict());
    }

    @Test
    void unPhotographeNeVoitPasLesLots() throws Exception {
        mvc.perform(get(BASE + "/" + UUID.randomUUID()).with(role("PHOTOGRAPHE"))).andExpect(status().isForbidden());
    }
}
