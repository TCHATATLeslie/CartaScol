package com.cartascol.etablissement.domain.model;

import com.cartascol.etablissement.domain.exception.EleveInvalideException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EleveTest {

    private final UUID classeId = UUID.randomUUID();
    private final LocalDate naissance = LocalDate.of(2012, 5, 3);

    @Test
    void creeUnEleveValide() {
        Eleve e = Eleve.creer(" MAT001 ", "Fokou", "Jean", naissance, "m", classeId);

        assertThat(e.getId()).isNotNull();
        assertThat(e.getMatricule()).isEqualTo("MAT001");
        assertThat(e.getSexe()).isEqualTo("M");
        assertThat(e.getClasseId()).isEqualTo(classeId);
        assertThat(e.getDateNaissance()).isEqualTo(naissance);
        assertThat(e.getNom()).isEqualTo("Fokou");
        assertThat(e.getPrenom()).isEqualTo("Jean");
    }

    @Test
    void refuseUnMatriculeVide() {
        assertThatThrownBy(() -> Eleve.creer(" ", "Fokou", "Jean", naissance, "M", classeId))
                .isInstanceOf(EleveInvalideException.class)
                .hasMessageContaining("matricule")
                .extracting("champ").isEqualTo("matricule");
    }

    @Test
    void refuseUnMatriculeTropLong() {
        assertThatThrownBy(() -> Eleve.creer("M".repeat(31), "Fokou", "Jean", naissance, "M", classeId))
                .isInstanceOf(EleveInvalideException.class)
                .hasMessageContaining("trop long");
    }

    @Test
    void refuseUnNomVide() {
        assertThatThrownBy(() -> Eleve.creer("MAT001", "", "Jean", naissance, "M", classeId))
                .isInstanceOf(EleveInvalideException.class)
                .extracting("champ").isEqualTo("nom");
    }

    @Test
    void refuseUnPrenomAbsent() {
        assertThatThrownBy(() -> Eleve.creer("MAT001", "Fokou", null, naissance, "M", classeId))
                .isInstanceOf(EleveInvalideException.class)
                .extracting("champ").isEqualTo("prenom");
    }

    @Test
    void refuseUneDateDeNaissanceAbsente() {
        assertThatThrownBy(() -> Eleve.creer("MAT001", "Fokou", "Jean", null, "M", classeId))
                .isInstanceOf(EleveInvalideException.class)
                .extracting("champ").isEqualTo("dateNaissance");
    }

    @Test
    void refuseUneDateDeNaissanceDansLeFutur() {
        assertThatThrownBy(() -> Eleve.creer("MAT001", "Fokou", "Jean", LocalDate.now().plusDays(1), "M", classeId))
                .isInstanceOf(EleveInvalideException.class)
                .hasMessageContaining("passé");
    }

    @Test
    void refuseUnSexeAutreQueMouF() {
        assertThatThrownBy(() -> Eleve.creer("MAT001", "Fokou", "Jean", naissance, "X", classeId))
                .isInstanceOf(EleveInvalideException.class)
                .extracting("champ").isEqualTo("sexe");
    }

    @Test
    void refuseUnSexeAbsent() {
        assertThatThrownBy(() -> Eleve.creer("MAT001", "Fokou", "Jean", naissance, null, classeId))
                .isInstanceOf(EleveInvalideException.class);
    }

    @Test
    void refuseUnEleveSansClasse() {
        assertThatThrownBy(() -> Eleve.creer("MAT001", "Fokou", "Jean", naissance, "F", null))
                .isInstanceOf(EleveInvalideException.class)
                .extracting("champ").isEqualTo("classe");
    }

    @Test
    void reconstitueUnEleveSansChangerSesDonnees() {
        UUID id = UUID.randomUUID();
        Eleve e = Eleve.reconstituer(id, classeId, "MAT9", "Ngo", "Awa", naissance, "F");

        assertThat(e.getId()).isEqualTo(id);
        assertThat(e.getMatricule()).isEqualTo("MAT9");
    }
}
