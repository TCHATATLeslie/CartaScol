package com.cartascol.shooting.domain.model;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AvancementTest {

    @Test
    void completeLesStatutsAbsentsEtCalculeLePourcentage() {
        var a = new Avancement(UUID.randomUUID(), Map.of(StatutPhoto.VALIDEE, 3L, StatutPhoto.EN_ATTENTE, 1L));

        assertThat(a.parStatut()).containsEntry(StatutPhoto.A_VALIDER, 0L).hasSize(5);
        assertThat(a.total()).isEqualTo(4);
        assertThat(a.pourcentageValide()).isEqualTo(75);
    }

    @Test
    void zeroPourCentQuandLaClasseEstVide() {
        assertThat(new Avancement(UUID.randomUUID(), Map.of()).pourcentageValide()).isZero();
    }
}
