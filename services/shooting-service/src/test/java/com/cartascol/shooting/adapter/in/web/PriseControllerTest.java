package com.cartascol.shooting.adapter.in.web;

import com.cartascol.shooting.application.port.in.ConsulterShootingUseCase;
import com.cartascol.shooting.application.port.in.ValiderPhotoUseCase;
import com.cartascol.shooting.config.SecurityConfig;
import com.cartascol.shooting.domain.exception.TransitionInterditeException;
import com.cartascol.shooting.domain.model.PrisePhoto;
import com.cartascol.shooting.domain.model.StatutPhoto;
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

@WebMvcTest(controllers = PriseController.class, properties = "spring.cloud.config.enabled=false")
@Import(SecurityConfig.class)
class PriseControllerTest {

    private static final String BASE = "/api/shooting/v1/prises";

    @Autowired MockMvc mvc;
    @MockBean JwtDecoder jwtDecoder;
    @MockBean ConsulterShootingUseCase consulter;
    @MockBean ValiderPhotoUseCase validation;

    private final UUID operateur = UUID.randomUUID();

    private static RequestPostProcessor role(String role, UUID sub) {
        return jwt().jwt(j -> j.subject(sub.toString())).authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private PrisePhoto aValider() {
        PrisePhoto p = PrisePhoto.nouvelle(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "Fokou Jean");
        UUID image = UUID.randomUUID();
        p.photoChargee(image, null);
        p.photoTraitee(image, true, null);
        return p;
    }

    @Test
    void lOperateurVoitLesPhotosAValiderParDefaut() throws Exception {
        when(consulter.prisesParStatut(StatutPhoto.A_VALIDER, null)).thenReturn(List.of(aValider()));

        mvc.perform(get(BASE).with(role("OPERATEUR", operateur)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].statut").value("A_VALIDER"));
    }

    @Test
    void filtreParStatutEtParClasse() throws Exception {
        UUID classe = UUID.randomUUID();
        when(consulter.prisesParStatut(StatutPhoto.REJETEE, classe)).thenReturn(List.of());

        mvc.perform(get(BASE).param("statut", "REJETEE").param("classeId", classe.toString())
                        .with(role("GESTIONNAIRE", operateur)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void renvoie400PourUnStatutInconnu() throws Exception {
        mvc.perform(get(BASE).param("statut", "IMPRIMEE").with(role("OPERATEUR", operateur)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unPhotographeNeVoitPasLaFileDeValidation() throws Exception {
        mvc.perform(get(BASE).with(role("PHOTOGRAPHE", operateur))).andExpect(status().isForbidden());
    }

    @Test
    void lOperateurValideAvecSonIdentifiant() throws Exception {
        PrisePhoto p = aValider();
        p.valider(operateur, Instant.parse("2026-12-03T10:00:00Z"));
        when(validation.valider(p.getId(), operateur)).thenReturn(p);

        mvc.perform(post(BASE + "/" + p.getId() + "/validation").with(role("OPERATEUR", operateur))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"VALIDER\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("VALIDEE"))
                .andExpect(jsonPath("$.validePar").value(operateur.toString()));
    }

    @Test
    void lOperateurRejetteAvecUnMotif() throws Exception {
        PrisePhoto p = aValider();
        p.rejeter("photo floue");
        when(validation.rejeter(p.getId(), "photo floue")).thenReturn(p);

        mvc.perform(post(BASE + "/" + p.getId() + "/validation").with(role("OPERATEUR", operateur))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"REJETER\",\"motif\":\"photo floue\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("REJETEE"))
                .andExpect(jsonPath("$.motifRejet").value("photo floue"));
    }

    @Test
    void refuseUneDecisionAbsente() throws Exception {
        mvc.perform(post(BASE + "/" + UUID.randomUUID() + "/validation").with(role("OPERATEUR", operateur))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.champ").value("decision"));
        verifyNoInteractions(validation);
    }

    @Test
    void renvoie409SiLaPhotoNEstPasAValider() throws Exception {
        when(validation.valider(any(), any())).thenThrow(new TransitionInterditeException("photo pas encore traitée"));

        mvc.perform(post(BASE + "/" + UUID.randomUUID() + "/validation").with(role("ADMIN", operateur))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"VALIDER\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void renvoie409SiDeuxOperateursValidentEnMemeTemps() throws Exception {
        when(validation.valider(any(), any()))
                .thenThrow(new ObjectOptimisticLockingFailureException(PrisePhoto.class, UUID.randomUUID()));

        mvc.perform(post(BASE + "/" + UUID.randomUUID() + "/validation").with(role("OPERATEUR", operateur))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"VALIDER\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void unGestionnaireNePeutPasValider() throws Exception {
        mvc.perform(post(BASE + "/" + UUID.randomUUID() + "/validation").with(role("GESTIONNAIRE", operateur))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"VALIDER\"}"))
                .andExpect(status().isForbidden());
    }
}
