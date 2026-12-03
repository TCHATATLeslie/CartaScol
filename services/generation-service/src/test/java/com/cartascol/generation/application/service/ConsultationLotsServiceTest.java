package com.cartascol.generation.application.service;

import com.cartascol.generation.application.port.out.LotRepository;
import com.cartascol.generation.application.port.out.StockageCartes;
import com.cartascol.generation.domain.exception.RessourceIntrouvableException;
import com.cartascol.generation.domain.model.Carte;
import com.cartascol.generation.domain.model.EleveAvecPhoto;
import com.cartascol.generation.domain.model.FormatLot;
import com.cartascol.generation.domain.model.Lot;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConsultationLotsServiceTest {

    @Mock LotRepository lots;
    @Mock StockageCartes stockage;
    @InjectMocks ConsultationLotsService service;

    private final UUID etab = UUID.randomUUID();
    private final Lot lot = Lot.demander(etab, "L", Set.of(UUID.randomUUID()), FormatLot.PNG, 1, null, Instant.now());

    @Test
    void renvoieLeFichierDUnLotGenere() throws Exception {
        Carte c = Carte.pour(lot.getId(), new EleveAvecPhoto(UUID.randomUUID(), etab, null, "M", "N", "P",
                UUID.randomUUID()), "2026-2027");
        c.generee();
        lot.demarrer();
        lot.carteTraitee();
        lot.terminer(List.of(c), lot.cleFichierPrevue(), Instant.now());
        when(lots.trouver(lot.getId())).thenReturn(Optional.of(lot));
        when(stockage.lire(lot.cleFichierPrevue())).thenReturn(new ByteArrayInputStream(new byte[]{3}));

        assertThat(service.fichier(lot.getId()).readAllBytes()).containsExactly(3);
    }

    @Test
    void erreur404TantQueLeLotNEstPasGenere() {
        when(lots.trouver(lot.getId())).thenReturn(Optional.of(lot));

        assertThatThrownBy(() -> service.fichier(lot.getId()))
                .isInstanceOf(RessourceIntrouvableException.class)
                .hasMessageContaining("EN_ATTENTE");
    }

    @Test
    void listeLesLotsDeLEtablissement() {
        when(lots.deLEtablissement(etab)).thenReturn(List.of(lot));

        assertThat(service.deLEtablissement(etab)).containsExactly(lot);
    }

    @Test
    void erreur404PourUnLotInconnu() {
        when(lots.trouver(any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.trouver(UUID.randomUUID())).isInstanceOf(RessourceIntrouvableException.class);
    }
}
