package com.cartascol.etablissement.domain.model;

import com.cartascol.etablissement.domain.exception.EtablissementInvalideException;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EtablissementTest {

    @Test
    void creeUnEtablissementAvecUnCodeUaiEnMajuscules() {
        Etablissement e = Etablissement.creer(" Lycée de Douala ", " 0123456a ", " Akwa ");

        assertThat(e.getId()).isNotNull();
        assertThat(e.getNom()).isEqualTo("Lycée de Douala");
        assertThat(e.getCodeUai()).isEqualTo("0123456A");
        assertThat(e.getAdresse()).isEqualTo("Akwa");
    }

    @Test
    void ladresseEstFacultative() {
        assertThat(Etablissement.creer("Lycée", "UAI1", " ").getAdresse()).isNull();
    }

    @Test
    void refuseUnNomVide() {
        assertThatThrownBy(() -> Etablissement.creer(" ", "UAI1", null))
                .isInstanceOf(EtablissementInvalideException.class)
                .extracting("champ").isEqualTo("nom");
    }

    @Test
    void refuseUnCodeUaiVide() {
        assertThatThrownBy(() -> Etablissement.creer("Lycée", null, null))
                .isInstanceOf(EtablissementInvalideException.class)
                .extracting("champ").isEqualTo("codeUai");
    }

    @Test
    void refuseUnCodeUaiTropLong() {
        assertThatThrownBy(() -> Etablissement.creer("Lycée", "U".repeat(21), null))
                .isInstanceOf(EtablissementInvalideException.class);
    }

    @Test
    void reconstitueUnEtablissement() {
        UUID id = UUID.randomUUID();
        assertThat(Etablissement.reconstituer(id, "L", "U", null).getId()).isEqualTo(id);
    }
}
