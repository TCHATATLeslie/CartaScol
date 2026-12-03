package com.cartascol.etablissement.adapter.in.web;

import com.cartascol.etablissement.adapter.in.EtablissementController;
import com.cartascol.etablissement.application.port.in.ConsulterEtablissementsUseCase;
import com.cartascol.etablissement.application.port.in.CreerEtablissementUseCase;
import com.cartascol.etablissement.config.SecurityConfig;
import com.cartascol.etablissement.domain.exception.ConflitException;
import com.cartascol.etablissement.domain.exception.EtablissementInvalideException;
import com.cartascol.etablissement.domain.exception.RessourceIntrouvableException;
import com.cartascol.etablissement.domain.model.Classe;
import com.cartascol.etablissement.domain.model.Eleve;
import com.cartascol.etablissement.domain.model.Etablissement;
import com.cartascol.etablissement.domain.model.PageEleves;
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
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = EtablissementController.class, properties = "spring.cloud.config.enabled=false")
@Import(SecurityConfig.class)
class EtablissementControllerTest {

    private static final String BASE = "/api/etablissement/v1";

    @Autowired MockMvc mvc;
    @MockBean JwtDecoder jwtDecoder;
    @MockBean CreerEtablissementUseCase creer;
    @MockBean ConsulterEtablissementsUseCase consulter;

    private static RequestPostProcessor role(String role) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Test
    void unAdminCreeUnEtablissement() throws Exception {
        when(creer.creer("Lycée de Douala", "UAI1", null)).thenReturn(Etablissement.creer("Lycée de Douala", "UAI1", null));

        mvc.perform(post(BASE + "/etablissements").with(role("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Lycée de Douala\",\"codeUai\":\"UAI1\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codeUai").value("UAI1"))
                .andExpect(jsonPath("$.id").isNotEmpty());
    }

    @Test
    void unGestionnaireNePeutPasCreerDEtablissement() throws Exception {
        mvc.perform(post(BASE + "/etablissements").with(role("GESTIONNAIRE"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nom\":\"L\",\"codeUai\":\"U\"}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(creer);
    }

    @Test
    void refuseUneRequeteSansNom() throws Exception {
        mvc.perform(post(BASE + "/etablissements").with(role("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"codeUai\":\"U\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.champ").value("nom"));
    }

    @Test
    void renvoie400AvecLeChampQuandLeDomaineRefuse() throws Exception {
        when(creer.creer(any(), any(), any())).thenThrow(new EtablissementInvalideException("codeUai", "code UAI trop long"));

        mvc.perform(post(BASE + "/etablissements").with(role("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nom\":\"L\",\"codeUai\":\"UUUU\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.champ").value("codeUai"))
                .andExpect(jsonPath("$.detail").value("code UAI trop long"));
    }

    @Test
    void renvoie409QuandLeCodeUaiExisteDeja() throws Exception {
        when(creer.creer(any(), any(), any())).thenThrow(new ConflitException("existe déjà"));

        mvc.perform(post(BASE + "/etablissements").with(role("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nom\":\"L\",\"codeUai\":\"U\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void listeLesEtablissements() throws Exception {
        when(consulter.lister()).thenReturn(List.of(Etablissement.creer("Lycée", "UAI1", "Akwa")));

        mvc.perform(get(BASE + "/etablissements").with(role("GESTIONNAIRE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].adresse").value("Akwa"));
    }

    @Test
    void listeLesClassesDUnEtablissement() throws Exception {
        UUID id = UUID.randomUUID();
        when(consulter.classesDe(id)).thenReturn(List.of(Classe.creer(id, "6e A", "6e", "2026-2027")));

        mvc.perform(get(BASE + "/etablissements/" + id + "/classes").with(role("PHOTOGRAPHE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].libelle").value("6e A"))
                .andExpect(jsonPath("$[0].anneeScolaire").value("2026-2027"));
    }

    @Test
    void renvoie404PourUnEtablissementInconnu() throws Exception {
        UUID id = UUID.randomUUID();
        when(consulter.classesDe(id)).thenThrow(new RessourceIntrouvableException("établissement introuvable"));

        mvc.perform(get(BASE + "/etablissements/" + id + "/classes").with(role("GESTIONNAIRE")))
                .andExpect(status().isNotFound());
    }

    @Test
    void renvoieUnePageDEleves() throws Exception {
        UUID classeId = UUID.randomUUID();
        Eleve e = Eleve.creer("M1", "Fokou", "Jean", LocalDate.of(2012, 5, 3), "M", classeId);
        when(consulter.elevesDe(classeId, 1, 20)).thenReturn(new PageEleves(List.of(e), 1, 20, 21));

        mvc.perform(get(BASE + "/classes/" + classeId + "/eleves?page=1&taille=20").with(role("OPERATEUR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(21))
                .andExpect(jsonPath("$.contenu[0].matricule").value("M1"))
                .andExpect(jsonPath("$.contenu[0].dateNaissance").value("2012-05-03"));
    }

    @Test
    void unImprimeurNeVoitPasLesEleves() throws Exception {
        mvc.perform(get(BASE + "/classes/" + UUID.randomUUID() + "/eleves").with(role("IMPRIMEUR")))
                .andExpect(status().isForbidden());
    }

    @Test
    void refuseSansJeton() throws Exception {
        mvc.perform(get(BASE + "/etablissements")).andExpect(status().isUnauthorized());
    }
}
