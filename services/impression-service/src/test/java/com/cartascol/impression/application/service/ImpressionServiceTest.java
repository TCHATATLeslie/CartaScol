package com.cartascol.impression.application.service;

import com.cartascol.events.LotGenere;
import com.cartascol.impression.application.port.out.EvenementsTraites;
import com.cartascol.impression.application.port.out.OrdreRepository;
import com.cartascol.impression.domain.exception.RessourceIntrouvableException;
import com.cartascol.impression.domain.exception.TransitionInterditeException;
import com.cartascol.impression.domain.model.ChangementStatut;
import com.cartascol.impression.domain.model.OrdreImpression;
import com.cartascol.impression.domain.model.StatutOrdre;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ImpressionServiceTest {

    private static final Instant MAINTENANT = Instant.parse("2026-12-03T11:00:00Z");

    @Mock OrdreRepository ordres;
    @Mock EvenementsTraites traites;
    private ImpressionService service;

    private final UUID eventId = UUID.randomUUID();
    private final UUID lot = UUID.randomUUID();
    private final UUID etab = UUID.randomUUID();
    private final UUID imprimeur = UUID.randomUUID();

    @BeforeEach
    void preparer() {
        service = new ImpressionService(ordres, traites, Clock.fixed(MAINTENANT, ZoneOffset.UTC));
    }

    private OrdreImpression ordre() {
        return OrdreImpression.pourLot(lot, etab, 30, "k", MAINTENANT);
    }

    @Test
    void lotGenereCreeUnOrdreAImprimer() {
        service.lotGenere(eventId, new LotGenere(lot, etab, 30, "PDF", lot + "/lot.pdf"));

        ArgumentCaptor<OrdreImpression> ordre = ArgumentCaptor.forClass(OrdreImpression.class);
        ArgumentCaptor<ChangementStatut> creation = ArgumentCaptor.forClass(ChangementStatut.class);
        verify(ordres).creer(ordre.capture(), creation.capture());
        assertThat(ordre.getValue().getLotId()).isEqualTo(lot);
        assertThat(ordre.getValue().getCreeLe()).isEqualTo(MAINTENANT);
        assertThat(creation.getValue().nouveau()).isEqualTo(StatutOrdre.A_IMPRIMER);
        verify(traites).marquer(eventId, "lot.genere");
    }

    @Test
    void unLotDejaConnuNeCreePasDeDeuxiemeOrdre() {
        when(ordres.existePourLot(lot)).thenReturn(true);

        service.lotGenere(eventId, new LotGenere(lot, etab, 30, "PDF", "k"));

        verify(ordres, never()).creer(any(), any());
        verify(traites).marquer(eventId, "lot.genere");
    }

    @Test
    void unEvenementDejaTraiteEstIgnore() {
        when(traites.dejaTraite(eventId)).thenReturn(true);

        service.lotGenere(eventId, new LotGenere(lot, etab, 30, "PDF", "k"));

        verifyNoInteractions(ordres);
    }

    @Test
    void changeLeStatutEtHistorise() {
        OrdreImpression o = ordre();
        when(ordres.trouver(o.getId())).thenReturn(Optional.of(o));

        OrdreImpression resultat = service.changer(o.getId(), StatutOrdre.EN_COURS, imprimeur, null);

        assertThat(resultat.getStatut()).isEqualTo(StatutOrdre.EN_COURS);
        verify(ordres).enregistrer(eq(o), eq(new ChangementStatut(o.getId(), StatutOrdre.A_IMPRIMER,
                StatutOrdre.EN_COURS, imprimeur, MAINTENANT, null)));
    }

    @Test
    void rienNEstEnregistreSiLaTransitionEstInterdite() {
        OrdreImpression o = ordre();
        when(ordres.trouver(o.getId())).thenReturn(Optional.of(o));

        assertThatThrownBy(() -> service.changer(o.getId(), StatutOrdre.LIVRE, imprimeur, null))
                .isInstanceOf(TransitionInterditeException.class);
        verify(ordres, never()).enregistrer(any(), any());
    }

    @Test
    void erreur404PourUnOrdreInconnu() {
        when(ordres.trouver(any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.trouver(UUID.randomUUID())).isInstanceOf(RessourceIntrouvableException.class);
    }

    @Test
    void renvoieLOrdreAvecSonHistorique() {
        OrdreImpression o = ordre();
        when(ordres.trouver(o.getId())).thenReturn(Optional.of(o));
        when(ordres.historique(o.getId())).thenReturn(List.of(o.creation()));

        var detail = service.trouver(o.getId());

        assertThat(detail.ordre()).isEqualTo(o);
        assertThat(detail.historique()).containsExactly(o.creation());
    }

    @Test
    void listeLaFileDeTravail() {
        OrdreImpression o = ordre();
        when(ordres.lister(StatutOrdre.A_IMPRIMER, null)).thenReturn(List.of(o));

        assertThat(service.lister(StatutOrdre.A_IMPRIMER, null)).containsExactly(o);
    }
}
