package com.cartascol.image.application.service;

import com.cartascol.image.application.port.out.ImageRepository;
import com.cartascol.image.application.port.out.StockagePhotos;
import com.cartascol.image.domain.exception.RessourceIntrouvableException;
import com.cartascol.image.domain.model.Image;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConsultationServiceTest {

    @Mock ImageRepository images;
    @Mock StockagePhotos stockage;
    @InjectMocks ConsultationService service;

    private final Image image = Image.recue(UUID.randomUUID(), UUID.randomUUID(), null, 600, 800, "png", Instant.now());

    @Test
    void renvoieLaPhotoTraitee() {
        image.demarrerTraitement();
        image.traitee(image.cleTraiteePrevue(), 0.9, Instant.now());
        when(images.trouver(image.getId())).thenReturn(Optional.of(image));
        when(stockage.lireTraitee(image.cleTraiteePrevue())).thenReturn(new byte[]{7});

        assertThat(service.photoTraitee(image.getId())).containsExactly(7);
    }

    @Test
    void erreur404TantQueLaPhotoNEstPasTraitee() {
        when(images.trouver(image.getId())).thenReturn(Optional.of(image));

        assertThatThrownBy(() -> service.photoTraitee(image.getId()))
                .isInstanceOf(RessourceIntrouvableException.class)
                .hasMessageContaining("RECU");
    }

    @Test
    void renvoieLaPhotoBrute() {
        when(images.trouver(image.getId())).thenReturn(Optional.of(image));
        when(stockage.lireBrute(image.getCleBrute())).thenReturn(new byte[]{5});

        assertThat(service.photoBrute(image.getId())).containsExactly(5);
    }

    @Test
    void erreur404PourUneImageInconnue() {
        when(images.trouver(any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.trouver(UUID.randomUUID())).isInstanceOf(RessourceIntrouvableException.class);
    }
}
