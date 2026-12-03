package com.cartascol.etablissement.domain.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class RapportImportTest {

    private final Eleve eleve = Eleve.creer("M1", "Fokou", "Jean", LocalDate.of(2012, 5, 3), "M", UUID.randomUUID());
    private final ErreurLigne erreur = new ErreurLigne(3, "nom", "nom obligatoire");

    private static RapportImport rapport(AnalyseImport a) {
        return RapportImport.depuis(UUID.randomUUID(), UUID.randomUUID(), "eleves.csv", a, Instant.now());
    }

    @Test
    void termineQuandToutesLesLignesSontAcceptees() {
        RapportImport r = rapport(new AnalyseImport(1, List.of(eleve), List.of(), List.of()));

        assertThat(r.statut()).isEqualTo(StatutImport.TERMINE);
        assertThat(r.nbImportes()).isEqualTo(1);
        assertThat(r.fichier()).isEqualTo("eleves.csv");
    }

    @Test
    void termineAvecErreursQuandUnePartieEstRefusee() {
        RapportImport r = rapport(new AnalyseImport(2, List.of(eleve), List.of(), List.of(erreur)));

        assertThat(r.statut()).isEqualTo(StatutImport.TERMINE_AVEC_ERREURS);
        assertThat(r.nbImportes()).isEqualTo(1);
    }

    @Test
    void echecQuandAucuneLigneNEstAcceptee() {
        assertThat(rapport(new AnalyseImport(1, List.of(), List.of(), List.of(erreur))).statut())
                .isEqualTo(StatutImport.ECHEC);
        assertThat(rapport(new AnalyseImport(0, List.of(), List.of(), List.of())).statut())
                .isEqualTo(StatutImport.ECHEC);
    }

    @Test
    void pageElevesCopieLaListe() {
        var page = new PageEleves(List.of(eleve), 0, 50, 1);
        assertThat(page.contenu()).containsExactly(eleve);
    }
}
