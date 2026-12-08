package com.cartascol.generation.application.service;

import com.cartascol.events.LotGenere;
import com.cartascol.generation.application.port.out.AssemblageLot;
import com.cartascol.generation.application.port.out.LotGenerePublisher;
import com.cartascol.generation.application.port.out.LotRepository;
import com.cartascol.generation.application.port.out.RenduCarte;
import com.cartascol.generation.application.port.out.SourcePhotos;
import com.cartascol.generation.application.port.out.StockageCartes;
import com.cartascol.generation.domain.exception.RessourceIntrouvableException;
import com.cartascol.generation.domain.model.Carte;
import com.cartascol.generation.domain.model.EleveAvecPhoto;
import com.cartascol.generation.domain.model.FormatLot;
import com.cartascol.generation.domain.model.Lot;
import com.cartascol.generation.domain.model.StatutCarte;
import com.cartascol.generation.domain.model.StatutLot;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GenerationServiceTest {

    private static final Instant MAINTENANT = Instant.parse("2026-12-03T10:05:00Z");

    @Mock LotRepository lots;
    @Mock SourcePhotos photos;
    @Mock RenduCarte rendu;
    @Mock AssemblageLot assemblage;
    @Mock AssemblageLot.Fichier fichier;
    @Mock StockageCartes stockage;
    @Mock LotGenerePublisher publisher;
    private GenerationService service;

    private final UUID etab = UUID.randomUUID();
    private Lot lot;
    private Carte jean;
    private Carte awa;

    @BeforeEach
    void preparer() {
        service = new GenerationService(lots, photos, rendu, assemblage, stockage, publisher,
                Clock.fixed(MAINTENANT, ZoneOffset.UTC));
        lot = Lot.demander(etab, "Lycée de Douala", Set.of(UUID.randomUUID()), FormatLot.PDF, 2, null, MAINTENANT);
        jean = Carte.pour(lot.getId(), new EleveAvecPhoto(UUID.randomUUID(), etab, null, "M1", "Fokou", "Jean",
                UUID.randomUUID()), "2026-2027");
        awa = Carte.pour(lot.getId(), new EleveAvecPhoto(UUID.randomUUID(), etab, null, "M2", "Ngo", "Awa",
                UUID.randomUUID()), "2026-2027");
    }

    private void lotAvecDeuxCartes() {
        when(lots.trouver(lot.getId())).thenReturn(Optional.of(lot));
        when(lots.cartes(lot.getId())).thenReturn(List.of(jean, awa));
        when(assemblage.ouvrir(FormatLot.PDF)).thenReturn(fichier);
    }

    @Test
    void genereChaqueCarteStockeLeFichierEtPublieLotGenere() {
        lotAvecDeuxCartes();
        when(photos.photoTraitee(any(), any(), any())).thenReturn(new byte[]{1});
        when(rendu.rendre(any())).thenReturn(new byte[]{2});
        Path pdf = Path.of("/tmp/lot.pdf");
        when(fichier.terminer()).thenReturn(pdf);

        service.generer(lot.getId());

        verify(fichier).ajouter("M1.png", new byte[]{2});
        verify(fichier).ajouter("M2.png", new byte[]{2});
        verify(lots, times(2)).enregistrerAvancement(eq(lot), any());
        verify(stockage).deposer(lot.cleFichierPrevue(), pdf, "application/pdf");
        verify(fichier).close();
        assertThat(lot.getStatut()).isEqualTo(StatutLot.GENERE);
        assertThat(lot.getTermineLe()).isEqualTo(MAINTENANT);
        verify(publisher).publier(new LotGenere(lot.getId(), etab, 2, "PDF", lot.cleFichierPrevue()));
    }

    @Test
    void uneCarteSansPhotoNeBloquePasLesAutres() {
        lotAvecDeuxCartes();
        when(photos.photoTraitee(etab, jean.getEleveId(), jean.getImageId()))
                .thenThrow(new RessourceIntrouvableException("absente"));
        when(photos.photoTraitee(etab, awa.getEleveId(), awa.getImageId())).thenReturn(new byte[]{1});
        when(rendu.rendre(any())).thenReturn(new byte[]{2});
        when(fichier.terminer()).thenReturn(Path.of("/tmp/lot.pdf"));

        service.generer(lot.getId());

        assertThat(jean.getStatut()).isEqualTo(StatutCarte.ECHEC);
        assertThat(awa.getStatut()).isEqualTo(StatutCarte.GENEREE);
        verify(publisher).publier(new LotGenere(lot.getId(), etab, 1, "PDF", lot.cleFichierPrevue()));
    }

    @Test
    void lotEnEchecSiAucunePhotoNEstDisponible() {
        lotAvecDeuxCartes();
        when(photos.photoTraitee(any(), any(), any())).thenThrow(new RessourceIntrouvableException("absente"));

        service.generer(lot.getId());

        assertThat(lot.getStatut()).isEqualTo(StatutLot.ECHEC);
        verifyNoInteractions(stockage, publisher, rendu);
    }

    @Test
    void unePanneDuStockageRemontePourQueRabbitMQReessaie() {
        lotAvecDeuxCartes();
        when(photos.photoTraitee(any(), any(), any())).thenThrow(new IllegalStateException("stockage indisponible"));

        assertThatThrownBy(() -> service.generer(lot.getId())).isInstanceOf(IllegalStateException.class);

        assertThat(lot.getStatut()).isEqualTo(StatutLot.EN_COURS);
        verify(fichier).close();
        verifyNoInteractions(publisher);
    }

    @Test
    void unLotDejaTermineNEstPasRegenere() {
        lot.demarrer();
        lot.carteTraitee();
        lot.carteTraitee();
        lot.terminer(List.of(), "x", MAINTENANT);
        when(lots.trouver(lot.getId())).thenReturn(Optional.of(lot));

        service.generer(lot.getId());

        verify(lots, never()).enregistrer(any());
        verifyNoInteractions(assemblage, publisher);
    }

    @Test
    void ignoreUnLotInconnu() {
        when(lots.trouver(any())).thenReturn(Optional.empty());

        service.generer(UUID.randomUUID());

        verifyNoInteractions(assemblage, publisher);
    }
}
