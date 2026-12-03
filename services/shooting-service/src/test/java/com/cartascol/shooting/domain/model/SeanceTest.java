package com.cartascol.shooting.domain.model;

import com.cartascol.shooting.domain.exception.DonneeInvalideException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SeanceTest {

    private final LocalDate aujourdhui = LocalDate.of(2026, 12, 3);
    private final UUID etab = UUID.randomUUID();
    private final UUID classe = UUID.randomUUID();
    private final UUID photographe = UUID.randomUUID();

    @Test
    void planifieUneSeance() {
        Seance s = Seance.planifier(etab, classe, photographe, aujourdhui, aujourdhui);

        assertThat(s.getId()).isNotNull();
        assertThat(s.getStatut()).isEqualTo(StatutSeance.PLANIFIEE);
        assertThat(s.getClasseId()).isEqualTo(classe);
        assertThat(s.getEtablissementId()).isEqualTo(etab);
        assertThat(s.getPhotographeId()).isEqualTo(photographe);
        assertThat(s.getDatePrevue()).isEqualTo(aujourdhui);
    }

    @Test
    void refuseUneDatePassee() {
        assertThatThrownBy(() -> Seance.planifier(etab, classe, photographe, aujourdhui.minusDays(1), aujourdhui))
                .isInstanceOf(DonneeInvalideException.class)
                .extracting("champ").isEqualTo("datePrevue");
    }

    @Test
    void refuseLesChampsManquants() {
        assertThatThrownBy(() -> Seance.planifier(null, classe, photographe, aujourdhui, aujourdhui))
                .isInstanceOf(DonneeInvalideException.class).extracting("champ").isEqualTo("etablissementId");
        assertThatThrownBy(() -> Seance.planifier(etab, null, photographe, aujourdhui, aujourdhui))
                .isInstanceOf(DonneeInvalideException.class).extracting("champ").isEqualTo("classeId");
        assertThatThrownBy(() -> Seance.planifier(etab, classe, null, aujourdhui, aujourdhui))
                .isInstanceOf(DonneeInvalideException.class).extracting("champ").isEqualTo("photographeId");
        assertThatThrownBy(() -> Seance.planifier(etab, classe, photographe, null, aujourdhui))
                .isInstanceOf(DonneeInvalideException.class).extracting("champ").isEqualTo("datePrevue");
    }

    @Test
    void reconstitueUneSeance() {
        UUID id = UUID.randomUUID();
        assertThat(Seance.reconstituer(id, etab, classe, photographe, aujourdhui, StatutSeance.TERMINEE).getStatut())
                .isEqualTo(StatutSeance.TERMINEE);
    }
}
