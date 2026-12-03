package com.cartascol.shooting.application.service;

import com.cartascol.events.PhotoValidee;
import com.cartascol.shooting.application.port.out.PhotoValideePublisher;
import com.cartascol.shooting.application.port.out.PrisePhotoRepository;
import com.cartascol.shooting.domain.exception.RessourceIntrouvableException;
import com.cartascol.shooting.domain.exception.TransitionInterditeException;
import com.cartascol.shooting.domain.model.PrisePhoto;
import com.cartascol.shooting.domain.model.StatutPhoto;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ValidationServiceTest {

    private static final Instant MAINTENANT = Instant.parse("2026-12-03T10:00:00Z");

    @Mock PrisePhotoRepository prises;
    @Mock PhotoValideePublisher publisher;
    private ValidationService service;

    private final UUID image = UUID.randomUUID();
    private final UUID operateur = UUID.randomUUID();
    private PrisePhoto prise;

    @BeforeEach
    void preparer() {
        service = new ValidationService(prises, publisher, Clock.fixed(MAINTENANT, ZoneOffset.UTC));
        prise = PrisePhoto.nouvelle(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "Fokou Jean");
        prise.photoChargee(image, null);
        prise.photoTraitee(image, true, null);
    }

    @Test
    void valideEnregistreEtPubliePhotoValidee() {
        when(prises.trouver(prise.getId())).thenReturn(Optional.of(prise));

        PrisePhoto resultat = service.valider(prise.getId(), operateur);

        assertThat(resultat.getStatut()).isEqualTo(StatutPhoto.VALIDEE);
        assertThat(resultat.getValideLe()).isEqualTo(MAINTENANT);
        verify(prises).enregistrer(prise);
        verify(publisher).publier(new PhotoValidee(prise.getEleveId(), image, prise.getEtablissementId(),
                prise.getClasseId(), operateur));
    }

    @Test
    void rejeteSansRienPublier() {
        when(prises.trouver(prise.getId())).thenReturn(Optional.of(prise));

        PrisePhoto resultat = service.rejeter(prise.getId(), "floue");

        assertThat(resultat.getStatut()).isEqualTo(StatutPhoto.REJETEE);
        verify(prises).enregistrer(prise);
        verify(publisher, never()).publier(any());
    }

    @Test
    void neRienPublierSiLaTransitionEstInterdite() {
        PrisePhoto enAttente = PrisePhoto.nouvelle(UUID.randomUUID(), UUID.randomUUID(), null, "Ngo Awa");
        when(prises.trouver(enAttente.getId())).thenReturn(Optional.of(enAttente));

        assertThatThrownBy(() -> service.valider(enAttente.getId(), operateur))
                .isInstanceOf(TransitionInterditeException.class);
        verify(publisher, never()).publier(any());
        verify(prises, never()).enregistrer(any());
    }

    @Test
    void erreur404PourUnePriseInconnue() {
        when(prises.trouver(any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.rejeter(UUID.randomUUID(), "floue"))
                .isInstanceOf(RessourceIntrouvableException.class);
    }
}
