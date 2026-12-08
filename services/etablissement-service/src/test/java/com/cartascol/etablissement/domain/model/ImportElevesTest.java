package com.cartascol.etablissement.domain.model;

import com.cartascol.etablissement.domain.exception.EleveInvalideException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ImportElevesTest {

    private static final String ANNEE = "2026-2027";
    private final UUID etablissementId = UUID.randomUUID();

    private static LigneEleve ligne(int num, String matricule, String classe) {
        return new LigneEleve(num, matricule, "Fokou", "Jean", "2012-05-03", "M", classe, "6e");
    }

    @Test
    void accepteDesLignesValidesEtCreeLesClassesManquantesUneSeuleFois() {
        var lignes = List.of(ligne(2, "M1", "6e A"), ligne(3, "M2", "6E  a"), ligne(4, "M3", "6e B"));

        AnalyseImport a = ImportEleves.analyser(etablissementId, ANNEE, lignes, Set.of(), List.of());

        assertThat(a.nbLignes()).isEqualTo(3);
        assertThat(a.erreurs()).isEmpty();
        assertThat(a.elevesValides()).extracting(Eleve::getMatricule).containsExactly("M1", "M2", "M3");
        assertThat(a.nouvellesClasses()).extracting(Classe::getLibelle).containsExactly("6e A", "6e B");
        assertThat(a.elevesValides().get(0).getClasseId()).isEqualTo(a.elevesValides().get(1).getClasseId());
    }

    @Test
    void reutiliseUneClasseQuiExisteDeja() {
        Classe existante = Classe.creer(etablissementId, "6e A", "6e", ANNEE);

        AnalyseImport a = ImportEleves.analyser(etablissementId, ANNEE, List.of(ligne(2, "M1", "6E A")),
                Set.of(), List.of(existante));

        assertThat(a.nouvellesClasses()).isEmpty();
        assertThat(a.elevesValides().get(0).getClasseId()).isEqualTo(existante.getId());
    }

    @Test
    void refuseUnMatriculeDejaEnregistreEnBase() {
        AnalyseImport a = ImportEleves.analyser(etablissementId, ANNEE, List.of(ligne(2, "M1", "6e A")),
                Set.of("M1"), List.of());

        assertThat(a.elevesValides()).isEmpty();
        assertThat(a.erreurs()).containsExactly(new ErreurLigne(2, "matricule", "matricule déjà enregistré : M1"));
        assertThat(a.nouvellesClasses()).as("pas de classe créée pour une ligne refusée").isEmpty();
    }

    @Test
    void refuseLaDeuxiemeOccurrenceDUnMatriculeEnDoubleDansLeFichier() {
        AnalyseImport a = ImportEleves.analyser(etablissementId, ANNEE,
                List.of(ligne(2, "M1", "6e A"), ligne(3, "M1", "6e A")), Set.of(), List.of());

        assertThat(a.elevesValides()).hasSize(1);
        assertThat(a.erreurs()).singleElement()
                .satisfies(e -> {
                    assertThat(e.numLigne()).isEqualTo(3);
                    assertThat(e.message()).contains("en double");
                });
    }

    @Test
    void uneLigneInvalideNeBloquePasLesAutres() {
        var lignes = List.of(
                ligne(2, "M1", "6e A"),
                new LigneEleve(3, "", "Fokou", "Jean", "2012-05-03", "M", "6e A", "6e"),
                new LigneEleve(4, "M3", "Fokou", "Jean", "pas une date", "M", "6e A", "6e"),
                new LigneEleve(5, "M4", "Fokou", "Jean", "2012-05-03", "M", "", ""),
                ligne(6, "M5", "6e A"));

        AnalyseImport a = ImportEleves.analyser(etablissementId, ANNEE, lignes, Set.of(), List.of());

        assertThat(a.elevesValides()).extracting(Eleve::getMatricule).containsExactly("M1", "M5");
        assertThat(a.erreurs()).extracting(ErreurLigne::numLigne).containsExactly(3, 4, 5);
        assertThat(a.erreurs()).extracting(ErreurLigne::champ).containsExactly("matricule", "dateNaissance", "classe");
    }

    @Test
    void accepteLesFormatsDeDateCourants() {
        assertThat(ImportEleves.parserDate("2012-05-03")).isEqualTo(LocalDate.of(2012, 5, 3));
        assertThat(ImportEleves.parserDate("03/05/2012")).isEqualTo(LocalDate.of(2012, 5, 3));
        assertThat(ImportEleves.parserDate(" 03-05-2012 ")).isEqualTo(LocalDate.of(2012, 5, 3));
    }

    @Test
    void refuseUneDateVide() {
        assertThatThrownBy(() -> ImportEleves.parserDate(" "))
                .isInstanceOf(EleveInvalideException.class)
                .hasMessageContaining("obligatoire");
    }

    @Test
    void decoupeEnPaquets() {
        assertThat(ImportEleves.decouper(List.of(1, 2, 3, 4, 5), 2))
                .containsExactly(List.of(1, 2), List.of(3, 4), List.of(5));
        assertThat(ImportEleves.decouper(List.of(), 500)).isEmpty();
    }

    @Test
    void refuseUneTailleDePaquetNulle() {
        assertThatThrownBy(() -> ImportEleves.decouper(List.of(1), 0)).isInstanceOf(IllegalArgumentException.class);
    }
}
