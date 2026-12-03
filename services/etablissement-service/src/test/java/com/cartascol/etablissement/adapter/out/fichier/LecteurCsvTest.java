package com.cartascol.etablissement.adapter.out.fichier;

import com.cartascol.etablissement.domain.exception.FichierIllisibleException;
import com.cartascol.etablissement.domain.model.LigneEleve;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LecteurCsvTest {

    private final LecteurCsv lecteur = new LecteurCsv();

    private static InputStream csv(String texte) {
        return new ByteArrayInputStream(texte.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void accepteSeulementLesFichiersCsv() {
        assertThat(lecteur.accepte("ELEVES.CSV")).isTrue();
        assertThat(lecteur.accepte("eleves.xlsx")).isFalse();
    }

    @Test
    void litUnCsvAvecPointVirguleEtEnteteEnFrancais() {
        String texte = "﻿Matricule;Nom;Prénom;Date de naissance;Sexe;Classe;Niveau\n"
                + "M1;Fokou;Jean;03/05/2012;M;6e A;6e\n"
                + ";;;;;;\n"
                + "M2;Ngo;Awa;2012-01-10;F;6e B;6e\n";

        List<LigneEleve> lignes = lecteur.lire(csv(texte));

        assertThat(lignes).containsExactly(
                new LigneEleve(2, "M1", "Fokou", "Jean", "03/05/2012", "M", "6e A", "6e"),
                new LigneEleve(4, "M2", "Ngo", "Awa", "2012-01-10", "F", "6e B", "6e"));
    }

    @Test
    void litUnCsvAvecVirguleColonnesDansUnAutreOrdreEtSansNiveau() {
        String texte = "nom,matricule,classe,sexe,prenom,date_naissance\nFokou,M1,6e A,M,Jean,2012-05-03\nNgo,M2\n";

        List<LigneEleve> lignes = lecteur.lire(csv(texte));

        assertThat(lignes.get(0)).isEqualTo(new LigneEleve(2, "M1", "Fokou", "Jean", "2012-05-03", "M", "6e A", null));
        assertThat(lignes.get(1).prenom()).as("cellule absente en fin de ligne").isNull();
    }

    @Test
    void refuseUnFichierSansColonneObligatoire() {
        assertThatThrownBy(() -> lecteur.lire(csv("matricule;nom;prenom;sexe;classe\nM1;F;J;M;6e\n")))
                .isInstanceOf(FichierIllisibleException.class)
                .hasMessageContaining("datenaissance");
    }

    @Test
    void refuseUnFichierVide() {
        assertThatThrownBy(() -> lecteur.lire(csv(""))).isInstanceOf(FichierIllisibleException.class);
    }

    @Test
    void signaleUnFluxIllisible() {
        InputStream casse = new InputStream() {
            @Override
            public int read() throws IOException {
                throw new IOException("disque");
            }
        };
        assertThatThrownBy(() -> lecteur.lire(casse)).isInstanceOf(FichierIllisibleException.class);
    }

    @Test
    void signaleUnCsvMalFormé() {
        assertThatThrownBy(() -> lecteur.lire(csv("matricule;nom\n\"M1;sans fin")))
                .isInstanceOf(FichierIllisibleException.class);
    }

    @Test
    void normaliseLesNomsDeColonnes() {
        assertThat(ColonnesFichier.normaliser("Date de naissance")).isEqualTo("datenaissance");
        assertThat(ColonnesFichier.normaliser("DATE_NAISSANCE")).isEqualTo("datenaissance");
        assertThat(ColonnesFichier.normaliser("Prénom")).isEqualTo("prenom");
        assertThat(ColonnesFichier.normaliser(null)).isEmpty();
    }
}
