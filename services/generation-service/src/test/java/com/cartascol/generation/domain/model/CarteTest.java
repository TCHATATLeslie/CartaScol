package com.cartascol.generation.domain.model;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CarteTest {

    private final UUID lot = UUID.randomUUID();

    private EleveAvecPhoto eleve(String matricule, String nom) {
        return new EleveAvecPhoto(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), matricule, nom, "Jean",
                UUID.randomUUID());
    }

    @Test
    void uneCarteReprendLesDonneesDeLEleve() {
        EleveAvecPhoto e = eleve("2026-001", "Fokou");
        Carte c = Carte.pour(lot, e, "2026-2027");

        assertThat(c.getStatut()).isEqualTo(StatutCarte.A_GENERER);
        assertThat(c.getNomComplet()).isEqualTo("Fokou Jean");
        assertThat(c.getImageId()).isEqualTo(e.imageId());
        assertThat(c.getEtablissementId()).isEqualTo(e.etablissementId());
        assertThat(c.getEleveId()).isEqualTo(e.eleveId());
        assertThat(c.getLotId()).isEqualTo(lot);
        assertThat(c.getAnneeScolaire()).isEqualTo("2026-2027");
        assertThat(c.nomFichier()).isEqualTo("2026-001.png");
    }

    @Test
    void leNomDeFichierNeGardeQueDesCaracteresSurs() {
        assertThat(Carte.pour(lot, eleve("A/B 7", "N"), "2026-2027").nomFichier()).isEqualTo("A_B_7.png");
    }

    @Test
    void leNomTropLongEstCoupe() {
        assertThat(Carte.pour(lot, eleve("M", "N".repeat(300)), "2026-2027").getNomComplet()).hasSize(Carte.NOM_MAX);
    }

    @Test
    void changeDeStatut() {
        Carte c = Carte.pour(lot, eleve("M", "N"), "2026-2027");
        c.generee();
        assertThat(c.getStatut()).isEqualTo(StatutCarte.GENEREE);
        c.echec();
        assertThat(c.getStatut()).isEqualTo(StatutCarte.ECHEC);
    }

    @Test
    void lesDonneesImprimeesSontConstruitesAvecUnBuilder() {
        Carte c = Carte.pour(lot, eleve("M1", "Fokou"), "2026-2027");

        DonneesCarte d = DonneesCarte.depuis(c, "Lycée de Douala", new byte[]{1});

        assertThat(d.nomEtablissement()).isEqualTo("Lycée de Douala");
        assertThat(d.nomComplet()).isEqualTo("Fokou Jean");
        assertThat(d.matricule()).isEqualTo("M1");
        assertThat(d.anneeScolaire()).isEqualTo("2026-2027");
    }

    @Test
    void leBuilderRefuseUneCarteIncomplete() {
        assertThatThrownBy(() -> DonneesCarte.builder().eleve("A").matricule("M").anneeScolaire("2026-2027")
                .photo(new byte[]{1}).build()).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> DonneesCarte.builder().etablissement("L").eleve("A").matricule("M")
                .anneeScolaire("2026-2027").build()).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void chaqueFormatASonExtension() {
        assertThat(FormatLot.PDF.extension()).isEqualTo("pdf");
        assertThat(FormatLot.PNG.typeMime()).isEqualTo("application/zip");
    }

    @Test
    void reconstitueUneCarte() {
        UUID id = UUID.randomUUID();
        Carte c = Carte.reconstituer(id, lot, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "A B", "M",
                "2026-2027", StatutCarte.GENEREE);

        assertThat(c.getId()).isEqualTo(id);
        assertThat(c.getStatut()).isEqualTo(StatutCarte.GENEREE);
    }
}
