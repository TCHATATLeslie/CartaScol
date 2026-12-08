package com.cartascol.image.application.service;

import com.cartascol.events.PhotoChargee;
import com.cartascol.image.application.port.out.EvenementsImagePublisher;
import com.cartascol.image.application.port.out.FileTraitement;
import com.cartascol.image.application.port.out.ImageRepository;
import com.cartascol.image.application.port.out.StockagePhotos;
import com.cartascol.image.application.port.out.TraitementImage;
import com.cartascol.image.domain.exception.DonneeInvalideException;
import com.cartascol.image.domain.exception.PhotoInexploitableException;
import com.cartascol.image.domain.model.FormatPhoto;
import com.cartascol.image.domain.model.Image;
import com.cartascol.image.domain.model.StatutImage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReceptionServiceTest {

    private static final Instant MAINTENANT = Instant.parse("2026-12-03T09:00:00Z");

    @Mock TraitementImage traitement;
    @Mock StockagePhotos stockage;
    @Mock ImageRepository images;
    @Mock EvenementsImagePublisher evenements;
    @Mock FileTraitement file;
    private ReceptionService service;

    private final UUID eleve = UUID.randomUUID();
    private final UUID etab = UUID.randomUUID();
    private final UUID seance = UUID.randomUUID();
    private final byte[] contenu = {1, 2, 3};

    @BeforeEach
    void preparer() {
        service = new ReceptionService(traitement, stockage, images, evenements, file,
                Clock.fixed(MAINTENANT, ZoneOffset.UTC));
    }

    @Test
    void stockeEnregistrePublieEtDemandeLeTraitement() {
        when(traitement.analyser(contenu)).thenReturn(new TraitementImage.Analyse(3000, 4000, "jpg", "image/jpeg"));

        Image image = service.recevoir(eleve, etab, seance, contenu);

        assertThat(image.getStatut()).isEqualTo(StatutImage.RECU);
        assertThat(image.getRecuLe()).isEqualTo(MAINTENANT);
        assertThat(image.getCleBrute()).endsWith(".jpg");
        InOrder ordre = inOrder(stockage, images, evenements, file);
        ordre.verify(stockage).deposerBrute(image.getCleBrute(), contenu, "image/jpeg");
        ordre.verify(images).enregistrer(image);
        ordre.verify(evenements).photoChargee(new PhotoChargee(image.getId(), eleve, seance, image.getCleBrute()));
        ordre.verify(file).demander(image.getId());
    }

    @Test
    void refuseUnFichierVide() {
        assertThatThrownBy(() -> service.recevoir(eleve, etab, null, new byte[0]))
                .isInstanceOf(DonneeInvalideException.class);
        assertThatThrownBy(() -> service.recevoir(eleve, etab, null, null))
                .isInstanceOf(DonneeInvalideException.class);
        verifyNoInteractions(traitement, stockage);
    }

    @Test
    void refuseUnFichierTropVolumineux() {
        byte[] gros = new byte[(int) FormatPhoto.TAILLE_MAX_OCTETS + 1];

        assertThatThrownBy(() -> service.recevoir(eleve, etab, null, gros))
                .isInstanceOf(DonneeInvalideException.class)
                .hasMessageContaining("8 Mo");
    }

    @Test
    void refuseUnePhotoTropPetiteSansRienStocker() {
        when(traitement.analyser(contenu)).thenReturn(new TraitementImage.Analyse(200, 300, "png", "image/png"));

        assertThatThrownBy(() -> service.recevoir(eleve, etab, null, contenu))
                .isInstanceOf(PhotoInexploitableException.class)
                .hasMessageContaining("200x300");
        verifyNoInteractions(stockage, images, evenements, file);
    }

    @Test
    void laisseRemonterUnFichierIllisible() {
        when(traitement.analyser(any())).thenThrow(new PhotoInexploitableException("format non reconnu"));

        assertThatThrownBy(() -> service.recevoir(eleve, etab, null, contenu))
                .isInstanceOf(PhotoInexploitableException.class);
        verifyNoInteractions(stockage);
    }
}
