package com.cartascol.etablissement.domain.model;

import com.cartascol.etablissement.domain.exception.ClasseInvalideException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ClasseTest {

    private final UUID etablissementId = UUID.randomUUID();

    @Test
    void creeUneClasse() {
        Classe c = Classe.creer(etablissementId, " 6e A ", "6e", "2026-2027");

        assertThat(c.getId()).isNotNull();
        assertThat(c.getLibelle()).isEqualTo("6e A");
        assertThat(c.getNiveau()).isEqualTo("6e");
        assertThat(c.getEtablissementId()).isEqualTo(etablissementId);
        assertThat(c.getAnneeScolaire()).isEqualTo("2026-2027");
    }

    @Test
    void reprendLeLibelleQuandLeNiveauEstVide() {
        assertThat(Classe.creer(etablissementId, "CM2", " ", "2026-2027").getNiveau()).isEqualTo("CM2");
    }

    @Test
    void refuseUnLibelleVide() {
        assertThatThrownBy(() -> Classe.creer(etablissementId, "", "6e", "2026-2027"))
                .isInstanceOf(ClasseInvalideException.class)
                .extracting("champ").isEqualTo("classe");
    }

    @Test
    void refuseUnLibelleTropLong() {
        assertThatThrownBy(() -> Classe.creer(etablissementId, "A".repeat(51), null, "2026-2027"))
                .isInstanceOf(ClasseInvalideException.class);
    }

    @Test
    void refuseUneClasseSansEtablissement() {
        assertThatThrownBy(() -> Classe.creer(null, "6e A", "6e", "2026-2027"))
                .isInstanceOf(ClasseInvalideException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"2026", "2026-2028", "26-27", "abcd-efgh"})
    void refuseUneAnneeScolaireMalFormee(String annee) {
        assertThatThrownBy(() -> Classe.creer(etablissementId, "6e A", "6e", annee))
                .isInstanceOf(ClasseInvalideException.class)
                .extracting("champ").isEqualTo("anneeScolaire");
    }

    @Test
    void refuseUneAnneeScolaireAbsente() {
        assertThatThrownBy(() -> Classe.creer(etablissementId, "6e A", "6e", null))
                .isInstanceOf(ClasseInvalideException.class);
    }

    @Test
    void calculeLAnneeScolaireDUneDate() {
        assertThat(Classe.anneeScolaireDe(LocalDate.of(2026, 12, 2))).isEqualTo("2026-2027");
        assertThat(Classe.anneeScolaireDe(LocalDate.of(2027, 3, 15))).isEqualTo("2026-2027");
        assertThat(Classe.anneeScolaireDe(LocalDate.of(2027, 9, 1))).isEqualTo("2027-2028");
    }

    @Test
    void comparerLesLibellesSansTenirCompteDesMajusculesNiDesEspaces() {
        assertThat(Classe.cle(" 6e   a ")).isEqualTo(Classe.cle("6E A"));
        assertThat(Classe.cle(null)).isEmpty();
    }

    @Test
    void reconstitueUneClasse() {
        UUID id = UUID.randomUUID();
        assertThat(Classe.reconstituer(id, etablissementId, "5e B", "5e", "2026-2027").getId()).isEqualTo(id);
    }
}
