package com.cartascol.image.application.service;

import com.cartascol.events.PhotoTraitee;
import com.cartascol.image.application.port.out.EvenementsImagePublisher;
import com.cartascol.image.application.port.out.ImageRepository;
import com.cartascol.image.application.port.out.StockagePhotos;
import com.cartascol.image.application.port.out.TraitementImage;
import com.cartascol.image.domain.exception.PhotoInexploitableException;
import com.cartascol.image.domain.model.Image;
import com.cartascol.image.domain.model.StatutImage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TraitementServiceTest {

    private static final Instant MAINTENANT = Instant.parse("2026-12-03T09:00:05Z");

    @Mock ImageRepository images;
    @Mock StockagePhotos stockage;
    @Mock TraitementImage traitement;
    @Mock EvenementsImagePublisher evenements;
    private TraitementService service;
    private Image image;
    private final byte[] brute = {1};
    private final byte[] png = {2};

    @BeforeEach
    void preparer() {
        service = new TraitementService(images, stockage, traitement, evenements, Clock.fixed(MAINTENANT, ZoneOffset.UTC));
        image = Image.recue(UUID.randomUUID(), UUID.randomUUID(), null, 3000, 4000, "jpg", MAINTENANT);
    }

    @Test
    void recadreStockeEtPubliePhotoTraitee() {
        when(images.trouver(image.getId())).thenReturn(Optional.of(image));
        when(stockage.lireBrute(image.getCleBrute())).thenReturn(brute);
        when(traitement.normaliser(brute)).thenReturn(new TraitementImage.PhotoNormalisee(png, 0.8));

        service.traiter(image.getId());

        assertThat(image.getStatut()).isEqualTo(StatutImage.TRAITE);
        assertThat(image.getTraiteLe()).isEqualTo(MAINTENANT);
        verify(stockage).deposerTraitee(image.cleTraiteePrevue(), png);
        verify(images, times(2)).enregistrer(image);
        verify(evenements).photoTraitee(new PhotoTraitee(image.getId(), image.getEleveId(), true,
                image.cleTraiteePrevue(), 0.8, null));
    }

    @Test
    void unePhotoInexploitablePasseEnEchecEtLeSignale() {
        when(images.trouver(image.getId())).thenReturn(Optional.of(image));
        when(stockage.lireBrute(any())).thenReturn(brute);
        when(traitement.normaliser(brute)).thenThrow(new PhotoInexploitableException("image illisible"));

        service.traiter(image.getId());

        assertThat(image.getStatut()).isEqualTo(StatutImage.ECHEC);
        verify(stockage, never()).deposerTraitee(any(), any());
        verify(evenements).photoTraitee(new PhotoTraitee(image.getId(), image.getEleveId(), false, null, null,
                "image illisible"));
    }

    @Test
    void unePanneTechniqueRemontePourQueRabbitMQReessaie() {
        when(images.trouver(image.getId())).thenReturn(Optional.of(image));
        when(stockage.lireBrute(any())).thenThrow(new IllegalStateException("stockage indisponible"));

        assertThatThrownBy(() -> service.traiter(image.getId())).isInstanceOf(IllegalStateException.class);

        assertThat(image.getNbTentatives()).isEqualTo(1);
        verify(images).enregistrer(image);
        verifyNoInteractions(evenements);
    }

    @Test
    void abandonneApresTroisTentatives() {
        Image usee = Image.reconstituer(image.getId(), image.getEleveId(), null, image.getEtablissementId(),
                image.getCleBrute(), 3000, 4000, MAINTENANT, StatutImage.EN_COURS, null, null, null,
                TraitementService.MAX_TENTATIVES - 1, null);
        when(images.trouver(usee.getId())).thenReturn(Optional.of(usee));
        when(stockage.lireBrute(any())).thenThrow(new IllegalStateException("stockage indisponible"));

        service.traiter(usee.getId());

        assertThat(usee.getStatut()).isEqualTo(StatutImage.ECHEC);
        assertThat(usee.getErreur()).contains("3 tentatives").contains("stockage indisponible");
        verify(evenements).photoTraitee(any());
    }

    @Test
    void uneImageDejaTraiteeNEstPasRetraitee() {
        image.demarrerTraitement();
        image.traitee("k", 0.5, MAINTENANT);
        when(images.trouver(image.getId())).thenReturn(Optional.of(image));

        service.traiter(image.getId());

        verifyNoInteractions(stockage, traitement, evenements);
        verify(images, never()).enregistrer(any());
    }

    @Test
    void ignoreUneImageInconnue() {
        when(images.trouver(any())).thenReturn(Optional.empty());

        service.traiter(UUID.randomUUID());

        verifyNoInteractions(stockage, evenements);
    }
}
