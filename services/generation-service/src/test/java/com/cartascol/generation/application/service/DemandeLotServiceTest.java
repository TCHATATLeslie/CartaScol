package com.cartascol.generation.application.service;

import com.cartascol.generation.application.port.out.ElevesPretsRepository;
import com.cartascol.generation.application.port.out.FileGeneration;
import com.cartascol.generation.application.port.out.LotRepository;
import com.cartascol.generation.domain.exception.DonneeInvalideException;
import com.cartascol.generation.domain.model.Carte;
import com.cartascol.generation.domain.model.EleveAvecPhoto;
import com.cartascol.generation.domain.model.FormatLot;
import com.cartascol.generation.domain.model.Lot;
import com.cartascol.generation.domain.model.StatutLot;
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
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DemandeLotServiceTest {

    private static final Instant MAINTENANT = Instant.parse("2026-12-03T10:00:00Z");

    @Mock ElevesPretsRepository eleves;
    @Mock LotRepository lots;
    @Mock FileGeneration file;
    private DemandeLotService service;

    private final UUID etab = UUID.randomUUID();
    private final UUID classe = UUID.randomUUID();
    private final UUID gestionnaire = UUID.randomUUID();

    @BeforeEach
    void preparer() {
        service = new DemandeLotService(eleves, lots, file, Clock.fixed(MAINTENANT, ZoneOffset.UTC));
    }

    private EleveAvecPhoto eleve(String matricule) {
        return new EleveAvecPhoto(UUID.randomUUID(), etab, classe, matricule, "Nom" + matricule, "P", UUID.randomUUID());
    }

    @Test
    void creeLeLotAvecUneCarteParEleveEtLeMetEnFile() {
        when(eleves.prets(etab, Set.of(classe))).thenReturn(List.of(eleve("M1"), eleve("M2")));

        Lot lot = service.demander(etab, "Lycée de Douala", Set.of(classe), "2026-2027", FormatLot.PDF, gestionnaire);

        assertThat(lot.getStatut()).isEqualTo(StatutLot.EN_ATTENTE);
        assertThat(lot.getNbCartes()).isEqualTo(2);
        assertThat(lot.getCreeLe()).isEqualTo(MAINTENANT);
        assertThat(lot.getDemandePar()).isEqualTo(gestionnaire);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Carte>> cartes = ArgumentCaptor.forClass(List.class);
        verify(lots).creer(eq(lot), cartes.capture());
        assertThat(cartes.getValue()).extracting(Carte::getMatricule).containsExactly("M1", "M2");
        assertThat(cartes.getValue()).allSatisfy(c -> assertThat(c.getAnneeScolaire()).isEqualTo("2026-2027"));
        verify(file).demander(lot.getId());
    }

    @Test
    void refuseUnLotSansElevePret() {
        when(eleves.prets(any(), any())).thenReturn(List.of());

        assertThatThrownBy(() -> service.demander(etab, "L", Set.of(classe), "2026-2027", FormatLot.PNG, gestionnaire))
                .isInstanceOf(DonneeInvalideException.class);
        verifyNoInteractions(lots, file);
    }

    @Test
    void refuseUneAnneeMalEcriteAvantToutAccesALaBase() {
        assertThatThrownBy(() -> service.demander(etab, "L", Set.of(classe), "2026", FormatLot.PDF, gestionnaire))
                .isInstanceOf(DonneeInvalideException.class);
        verifyNoInteractions(eleves, lots, file);
    }

    @Test
    void refuseUneDemandeSansClasse() {
        assertThatThrownBy(() -> service.demander(etab, "L", Set.of(), "2026-2027", FormatLot.PDF, gestionnaire))
                .isInstanceOf(DonneeInvalideException.class).extracting("champ").isEqualTo("classeIds");
        verifyNoInteractions(eleves);
    }
}
