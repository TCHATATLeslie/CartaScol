package com.cartascol.shooting.adapter.in.web;

import com.cartascol.shooting.application.port.in.ConsulterShootingUseCase;
import com.cartascol.shooting.application.port.in.PlanifierSeanceUseCase;
import com.cartascol.shooting.config.SecurityConfig;
import com.cartascol.shooting.domain.exception.DonneeInvalideException;
import com.cartascol.shooting.domain.exception.RessourceIntrouvableException;
import com.cartascol.shooting.domain.model.Avancement;
import com.cartascol.shooting.domain.model.PrisePhoto;
import com.cartascol.shooting.domain.model.Seance;
import com.cartascol.shooting.domain.model.StatutPhoto;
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

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = SeanceController.class, properties = "spring.cloud.config.enabled=false")
@Import(SecurityConfig.class)
class SeanceControllerTest {

    private static final String BASE = "/api/shooting/v1";

    @Autowired MockMvc mvc;
    @MockBean JwtDecoder jwtDecoder;
    @MockBean PlanifierSeanceUseCase planifier;
    @MockBean ConsulterShootingUseCase consulter;

    private final UUID etab = UUID.randomUUID();
    private final UUID classe = UUID.randomUUID();
    private final UUID photographe = UUID.randomUUID();
    private final LocalDate jour = LocalDate.of(2026, 12, 10);

    private static RequestPostProcessor role(String role, UUID sub) {
        return jwt().jwt(j -> j.subject(sub.toString())).authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private String corps(String date) {
        return "{\"etablissementId\":\"" + etab + "\",\"classeId\":\"" + classe + "\",\"photographeId\":\""
                + photographe + "\",\"datePrevue\":\"" + date + "\"}";
    }

    @Test
    void unGestionnairePlanifieUneSeance() throws Exception {
        when(planifier.planifier(etab, classe, photographe, jour))
                .thenReturn(Seance.planifier(etab, classe, photographe, jour, jour));

        mvc.perform(post(BASE + "/seances").with(role("GESTIONNAIRE", UUID.randomUUID()))
                        .contentType(MediaType.APPLICATION_JSON).content(corps("2026-12-10")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value("PLANIFIEE"))
                .andExpect(jsonPath("$.datePrevue").value("2026-12-10"));
    }

    @Test
    void unPhotographeNePeutPasPlanifier() throws Exception {
        mvc.perform(post(BASE + "/seances").with(role("PHOTOGRAPHE", photographe))
                        .contentType(MediaType.APPLICATION_JSON).content(corps("2026-12-10")))
                .andExpect(status().isForbidden());
        verifyNoInteractions(planifier);
    }

    @Test
    void refuseUneSeanceSansClasse() throws Exception {
        mvc.perform(post(BASE + "/seances").with(role("ADMIN", UUID.randomUUID()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"etablissementId\":\"" + etab + "\",\"photographeId\":\"" + photographe
                                + "\",\"datePrevue\":\"2026-12-10\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.champ").value("classeId"));
    }

    @Test
    void renvoie400AvecLeChampQuandLaDateEstPassee() throws Exception {
        when(planifier.planifier(any(), any(), any(), any()))
                .thenThrow(new DonneeInvalideException("datePrevue", "la date est passée"));

        mvc.perform(post(BASE + "/seances").with(role("ADMIN", UUID.randomUUID()))
                        .contentType(MediaType.APPLICATION_JSON).content(corps("2020-01-01")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.champ").value("datePrevue"));
    }

    @Test
    void renvoie400SiLaDateEstIllisible() throws Exception {
        mvc.perform(post(BASE + "/seances").with(role("ADMIN", UUID.randomUUID()))
                        .contentType(MediaType.APPLICATION_JSON).content(corps("10/12/2026")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void lePhotographeVoitSesPropresSeances() throws Exception {
        when(consulter.seancesDuPhotographe(photographe))
                .thenReturn(List.of(Seance.planifier(etab, classe, photographe, jour, jour)));

        mvc.perform(get(BASE + "/seances").with(role("PHOTOGRAPHE", photographe)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].photographeId").value(photographe.toString()));
    }

    @Test
    void unGestionnaireConsulteLesSeancesDUnPhotographe() throws Exception {
        when(consulter.seancesDuPhotographe(photographe)).thenReturn(List.of());

        mvc.perform(get(BASE + "/seances").param("photographeId", photographe.toString())
                        .with(role("GESTIONNAIRE", UUID.randomUUID())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void listeLesPrisesDUneSeance() throws Exception {
        UUID seance = UUID.randomUUID();
        when(consulter.prisesDeLaSeance(seance))
                .thenReturn(List.of(PrisePhoto.nouvelle(UUID.randomUUID(), classe, etab, "Fokou Jean")));

        mvc.perform(get(BASE + "/seances/" + seance + "/prises").with(role("PHOTOGRAPHE", photographe)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nomEleve").value("Fokou Jean"))
                .andExpect(jsonPath("$[0].statut").value("EN_ATTENTE"));
    }

    @Test
    void renvoie404PourUneSeanceInconnue() throws Exception {
        when(consulter.prisesDeLaSeance(any())).thenThrow(new RessourceIntrouvableException("séance introuvable"));

        mvc.perform(get(BASE + "/seances/" + UUID.randomUUID() + "/prises").with(role("PHOTOGRAPHE", photographe)))
                .andExpect(status().isNotFound());
    }

    @Test
    void donneLAvancementDUneClasse() throws Exception {
        when(consulter.avancement(classe))
                .thenReturn(new Avancement(classe, Map.of(StatutPhoto.VALIDEE, 3L, StatutPhoto.EN_ATTENTE, 1L)));

        mvc.perform(get(BASE + "/classes/" + classe + "/avancement").with(role("OPERATEUR", UUID.randomUUID())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(4))
                .andExpect(jsonPath("$.pourcentageValide").value(75))
                .andExpect(jsonPath("$.parStatut.REJETEE").value(0));
    }

    @Test
    void refuseUnAppelSansJeton() throws Exception {
        mvc.perform(get(BASE + "/seances")).andExpect(status().isUnauthorized());
    }
}
