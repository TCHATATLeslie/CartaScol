package com.cartascol.image.adapter.in.web;

import com.cartascol.image.application.port.in.ConsulterImagesUseCase;
import com.cartascol.image.application.port.in.RecevoirPhotoUseCase;
import com.cartascol.image.config.SecurityConfig;
import com.cartascol.image.domain.exception.DonneeInvalideException;
import com.cartascol.image.domain.exception.PhotoInexploitableException;
import com.cartascol.image.domain.exception.RessourceIntrouvableException;
import com.cartascol.image.domain.exception.TransitionInterditeException;
import com.cartascol.image.domain.model.Image;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ImageController.class, properties = "spring.cloud.config.enabled=false")
@Import(SecurityConfig.class)
class ImageControllerTest {

    private static final String BASE = "/api/image/v1";

    @Autowired MockMvc mvc;
    @MockBean JwtDecoder jwtDecoder;
    @MockBean RecevoirPhotoUseCase reception;
    @MockBean ConsulterImagesUseCase consultation;

    private final UUID eleve = UUID.randomUUID();
    private final UUID etab = UUID.randomUUID();
    private final MockMultipartFile fichier = new MockMultipartFile("fichier", "photo.jpg", "image/jpeg", new byte[]{1, 2});

    private static RequestPostProcessor role(String role) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private Image image(String extension) {
        return Image.recue(eleve, etab, null, 3000, 4000, extension, Instant.parse("2026-12-03T09:00:00Z"));
    }

    @Test
    void lePhotographeEnvoieUnePhotoEtRecoit202() throws Exception {
        UUID seance = UUID.randomUUID();
        when(reception.recevoir(eq(eleve), eq(etab), eq(seance), any())).thenReturn(image("jpg"));

        mvc.perform(multipart(BASE + "/photos").file(fichier).with(role("PHOTOGRAPHE"))
                        .param("eleveId", eleve.toString()).param("etablissementId", etab.toString())
                        .param("seanceId", seance.toString()))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.statut").value("RECU"))
                .andExpect(jsonPath("$.largeur").value(3000))
                .andExpect(jsonPath("$.cleBrute").doesNotExist());
    }

    @Test
    void laSeanceEstFacultative() throws Exception {
        when(reception.recevoir(eq(eleve), eq(etab), isNull(), any())).thenReturn(image("jpg"));

        mvc.perform(multipart(BASE + "/photos").file(fichier).with(role("ADMIN"))
                        .param("eleveId", eleve.toString()).param("etablissementId", etab.toString()))
                .andExpect(status().isAccepted());
    }

    @Test
    void unOperateurNePeutPasEnvoyerDePhoto() throws Exception {
        mvc.perform(multipart(BASE + "/photos").file(fichier).with(role("OPERATEUR"))
                        .param("eleveId", eleve.toString()).param("etablissementId", etab.toString()))
                .andExpect(status().isForbidden());
        verifyNoInteractions(reception);
    }

    @Test
    void renvoie400SansFichier() throws Exception {
        mvc.perform(multipart(BASE + "/photos").with(role("PHOTOGRAPHE"))
                        .param("eleveId", eleve.toString()).param("etablissementId", etab.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.champ").value("fichier"));
    }

    @Test
    void renvoie400SansEleve() throws Exception {
        mvc.perform(multipart(BASE + "/photos").file(fichier).with(role("PHOTOGRAPHE"))
                        .param("etablissementId", etab.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.champ").value("eleveId"));
    }

    @Test
    void renvoie400SiLIdentifiantEstIllisible() throws Exception {
        mvc.perform(multipart(BASE + "/photos").file(fichier).with(role("PHOTOGRAPHE"))
                        .param("eleveId", "abc").param("etablissementId", etab.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.champ").value("eleveId"));
    }

    @Test
    void renvoie400PourUnePhotoInexploitable() throws Exception {
        when(reception.recevoir(any(), any(), any(), any())).thenThrow(new PhotoInexploitableException("photo trop petite"));

        mvc.perform(multipart(BASE + "/photos").file(fichier).with(role("PHOTOGRAPHE"))
                        .param("eleveId", eleve.toString()).param("etablissementId", etab.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("photo trop petite"));
    }

    @Test
    void renvoie400PourUnFichierVide() throws Exception {
        when(reception.recevoir(any(), any(), any(), any())).thenThrow(new DonneeInvalideException("fichier", "vide"));

        mvc.perform(multipart(BASE + "/photos").file(fichier).with(role("PHOTOGRAPHE"))
                        .param("eleveId", eleve.toString()).param("etablissementId", etab.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.champ").value("fichier"));
    }

    @Test
    void donneLEtatDUneImage() throws Exception {
        Image i = image("jpg");
        when(consultation.trouver(i.getId())).thenReturn(i);

        mvc.perform(get(BASE + "/images/" + i.getId()).with(role("PHOTOGRAPHE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eleveId").value(eleve.toString()));
    }

    @Test
    void renvoieLaPhotoTraiteeEnPng() throws Exception {
        UUID id = UUID.randomUUID();
        when(consultation.photoTraitee(id)).thenReturn(new byte[]{4, 5});

        mvc.perform(get(BASE + "/images/" + id + "/traitee").with(role("OPERATEUR")))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(content().bytes(new byte[]{4, 5}));
    }

    @Test
    void renvoie404TantQueLaPhotoNEstPasTraitee() throws Exception {
        when(consultation.photoTraitee(any())).thenThrow(new RessourceIntrouvableException("pas encore traitée"));

        mvc.perform(get(BASE + "/images/" + UUID.randomUUID() + "/traitee").with(role("OPERATEUR")))
                .andExpect(status().isNotFound());
    }

    @Test
    void renvoieLaPhotoBruteAvecLeBonType() throws Exception {
        Image jpg = image("jpg");
        Image png = image("png");
        when(consultation.trouver(jpg.getId())).thenReturn(jpg);
        when(consultation.trouver(png.getId())).thenReturn(png);
        when(consultation.photoBrute(any())).thenReturn(new byte[]{1});

        mvc.perform(get(BASE + "/images/" + jpg.getId() + "/brute").with(role("OPERATEUR")))
                .andExpect(content().contentType(MediaType.IMAGE_JPEG));
        mvc.perform(get(BASE + "/images/" + png.getId() + "/brute").with(role("ADMIN")))
                .andExpect(content().contentType(MediaType.IMAGE_PNG));
    }

    @Test
    void unPhotographeNeVoitPasLesPhotosBrutes() throws Exception {
        mvc.perform(get(BASE + "/images/" + UUID.randomUUID() + "/brute").with(role("PHOTOGRAPHE")))
                .andExpect(status().isForbidden());
    }

    @Test
    void renvoie409PourUneTransitionInterdite() throws Exception {
        when(consultation.trouver(any())).thenThrow(new TransitionInterditeException("x"));

        mvc.perform(get(BASE + "/images/" + UUID.randomUUID()).with(role("ADMIN")))
                .andExpect(status().isConflict());
    }
}
