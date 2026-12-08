package com.cartascol.etablissement.adapter.in.web;

import com.cartascol.etablissement.adapter.in.ImportController;
import com.cartascol.etablissement.application.port.in.ImporterElevesUseCase;
import com.cartascol.etablissement.config.SecurityConfig;
import com.cartascol.etablissement.domain.exception.FichierIllisibleException;
import com.cartascol.etablissement.domain.exception.RessourceIntrouvableException;
import com.cartascol.etablissement.domain.model.ErreurLigne;
import com.cartascol.etablissement.domain.model.RapportImport;
import com.cartascol.etablissement.domain.model.StatutImport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ImportController.class, properties = "spring.cloud.config.enabled=false")
@Import(SecurityConfig.class)
class ImportControllerTest {

    private static final String BASE = "/api/etablissement/v1";

    @Autowired MockMvc mvc;
    @MockBean JwtDecoder jwtDecoder;
    @MockBean ImporterElevesUseCase importer;

    private final UUID etablissementId = UUID.randomUUID();
    private final MockMultipartFile fichier = new MockMultipartFile("fichier", "eleves.csv", "text/csv",
            "matricule;nom\nM1;Fokou\n".getBytes());

    private static RequestPostProcessor role(String role) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private RapportImport rapport() {
        return new RapportImport(UUID.randomUUID(), etablissementId, "eleves.csv", 3,
                List.of(new ErreurLigne(3, "nom", "nom obligatoire")), StatutImport.TERMINE_AVEC_ERREURS,
                Instant.parse("2026-12-02T08:00:00Z"));
    }

    @Test
    void unGestionnaireImporteUnFichierEtRecoitLeRapport() throws Exception {
        when(importer.importer(eq(etablissementId), eq("eleves.csv"), any())).thenReturn(rapport());

        mvc.perform(multipart(BASE + "/etablissements/" + etablissementId + "/imports").file(fichier)
                        .with(role("GESTIONNAIRE")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value("TERMINE_AVEC_ERREURS"))
                .andExpect(jsonPath("$.nbImportes").value(2))
                .andExpect(jsonPath("$.nbErreurs").value(1))
                .andExpect(jsonPath("$.erreurs[0].numLigne").value(3))
                .andExpect(jsonPath("$.erreurs[0].message").value("nom obligatoire"));
    }

    @Test
    void unPhotographeNePeutPasImporter() throws Exception {
        mvc.perform(multipart(BASE + "/etablissements/" + etablissementId + "/imports").file(fichier)
                        .with(role("PHOTOGRAPHE")))
                .andExpect(status().isForbidden());
        verifyNoInteractions(importer);
    }

    @Test
    void refuseUnFichierVide() throws Exception {
        var vide = new MockMultipartFile("fichier", "eleves.csv", "text/csv", new byte[0]);

        mvc.perform(multipart(BASE + "/etablissements/" + etablissementId + "/imports").file(vide)
                        .with(role("GESTIONNAIRE")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("fichier vide"));
    }

    @Test
    void refuseUneRequeteSansFichier() throws Exception {
        mvc.perform(multipart(BASE + "/etablissements/" + etablissementId + "/imports").with(role("GESTIONNAIRE")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void renvoie400QuandLeFichierEstIllisible() throws Exception {
        when(importer.importer(any(), any(), any())).thenThrow(new FichierIllisibleException("colonne manquante : nom"));

        mvc.perform(multipart(BASE + "/etablissements/" + etablissementId + "/imports").file(fichier)
                        .with(role("ADMIN")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("colonne manquante : nom"));
    }

    @Test
    void renvoieUnRapportExistant() throws Exception {
        RapportImport r = rapport();
        when(importer.rapport(r.id())).thenReturn(r);

        mvc.perform(get(BASE + "/imports/" + r.id()).with(role("GESTIONNAIRE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fichier").value("eleves.csv"));
    }

    @Test
    void renvoie404PourUnRapportInconnu() throws Exception {
        UUID id = UUID.randomUUID();
        when(importer.rapport(id)).thenThrow(new RessourceIntrouvableException("import introuvable"));

        mvc.perform(get(BASE + "/imports/" + id).with(role("GESTIONNAIRE")))
                .andExpect(status().isNotFound());
    }
}
