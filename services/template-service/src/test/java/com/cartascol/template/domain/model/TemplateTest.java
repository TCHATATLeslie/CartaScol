package com.cartascol.template.domain.model;

import com.cartascol.template.domain.exception.DonneeInvalideException;
import com.cartascol.template.domain.exception.TransitionInterditeException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.EnumSet;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TemplateTest {

    private static final Instant T0 = Instant.parse("2026-12-05T08:00:00Z");
    private final UUID etab = UUID.randomUUID();

    private Template brouillon() {
        return Template.creer(etab, "  Carte lycée 2026  ", Apparence.parDefaut(), T0);
    }

    @Test
    void unNouveauModeleEstUnBrouillonEnVersionUn() {
        Template t = brouillon();

        assertThat(t.getTemplateId()).isNotNull();
        assertThat(t.getNumero()).isEqualTo(1);
        assertThat(t.getNom()).isEqualTo("Carte lycée 2026");
        assertThat(t.getStatut()).isEqualTo(StatutTemplate.BROUILLON);
        assertThat(t.getEtablissementId()).isEqualTo(etab);
        assertThat(t.getCreeLe()).isEqualTo(T0);
        assertThat(t.getModifieLe()).isEqualTo(T0);
        assertThat(t.getVersion()).isZero();
    }

    @Test
    void refuseUnModeleIncomplet() {
        assertThatThrownBy(() -> Template.creer(null, "Carte", Apparence.parDefaut(), T0))
                .isInstanceOf(DonneeInvalideException.class).extracting("champ").isEqualTo("etablissementId");
        assertThatThrownBy(() -> Template.creer(etab, " ab ", Apparence.parDefaut(), T0))
                .extracting("champ").isEqualTo("nom");
        assertThatThrownBy(() -> Template.creer(etab, "x".repeat(Template.NOM_MAX + 1), Apparence.parDefaut(), T0))
                .extracting("champ").isEqualTo("nom");
        assertThatThrownBy(() -> Template.creer(etab, null, Apparence.parDefaut(), T0))
                .extracting("champ").isEqualTo("nom");
        assertThatThrownBy(() -> Template.creer(etab, "Carte", null, T0))
                .extracting("champ").isEqualTo("apparence");
    }

    @Test
    void unBrouillonSeModifie() {
        Template t = brouillon();
        Apparence bleue = new Apparence("#003366", "#FFFFFF", Orientation.PORTRAIT,
                EnumSet.of(ChampCarte.NOM_COMPLET, ChampCarte.MATRICULE), false, "logos/lycee.png");

        t.modifier("Carte bleue", bleue, T0.plusSeconds(60));

        assertThat(t.getNom()).isEqualTo("Carte bleue");
        assertThat(t.getApparence()).isEqualTo(bleue);
        assertThat(t.getModifieLe()).isEqualTo(T0.plusSeconds(60));
    }

    @Test
    void uneVersionPublieeEstFigee() {
        Template t = brouillon();
        t.publier(T0.plusSeconds(60));

        assertThat(t.getStatut()).isEqualTo(StatutTemplate.PUBLIE);
        assertThatThrownBy(() -> t.modifier("Autre nom", Apparence.parDefaut(), T0))
                .isInstanceOf(TransitionInterditeException.class)
                .hasMessageContaining("nouvelle version");
    }

    @Test
    void refuseDePublierUneCarteSansNomNiMatricule() {
        Template t = Template.creer(etab, "Carte minimale", new Apparence("#FFFFFF", "#000000",
                Orientation.PAYSAGE, EnumSet.of(ChampCarte.CLASSE), true, null), T0);

        assertThatThrownBy(() -> t.publier(T0))
                .isInstanceOf(DonneeInvalideException.class).extracting("champ").isEqualTo("champs");
        assertThat(t.getStatut()).isEqualTo(StatutTemplate.BROUILLON);
    }

    @Test
    void uneNouvelleVersionRepartDeLaVersionPubliee() {
        Template v1 = brouillon();
        v1.publier(T0);

        Template v2 = v1.nouvelleVersion(T0.plusSeconds(3600));

        assertThat(v2.getTemplateId()).isEqualTo(v1.getTemplateId());
        assertThat(v2.getNumero()).isEqualTo(2);
        assertThat(v2.getStatut()).isEqualTo(StatutTemplate.BROUILLON);
        assertThat(v2.getNom()).isEqualTo(v1.getNom());
        assertThat(v2.getApparence()).isEqualTo(v1.getApparence());
        assertThat(v2.getCreeLe()).isEqualTo(T0.plusSeconds(3600));
        assertThat(v1.getStatut()).isEqualTo(StatutTemplate.PUBLIE);
    }

    @Test
    void pasDeNouvelleVersionDepuisUnBrouillon() {
        assertThatThrownBy(() -> brouillon().nouvelleVersion(T0))
                .isInstanceOf(TransitionInterditeException.class).hasMessageContaining("brouillon");
    }

    @Test
    void uneVersionPublieePeutEtreArchiveeMaisPasUnBrouillon() {
        Template t = brouillon();

        assertThatThrownBy(() -> t.archiver(T0))
                .isInstanceOf(TransitionInterditeException.class)
                .hasMessageContaining("BROUILLON").hasMessageContaining("ARCHIVE");

        t.publier(T0);
        t.archiver(T0.plusSeconds(10));
        assertThat(t.getStatut()).isEqualTo(StatutTemplate.ARCHIVE);
        assertThat(t.getModifieLe()).isEqualTo(T0.plusSeconds(10));
        assertThatThrownBy(() -> t.publier(T0)).isInstanceOf(TransitionInterditeException.class);
    }

    @Test
    void cycleDeVieDesStatuts() {
        assertThat(StatutTemplate.BROUILLON.peutPasserA(StatutTemplate.PUBLIE)).isTrue();
        assertThat(StatutTemplate.BROUILLON.peutPasserA(StatutTemplate.ARCHIVE)).isFalse();
        assertThat(StatutTemplate.ARCHIVE.suivants()).isEmpty();
    }

    @Test
    void reconstitueUneVersionEnregistree() {
        UUID id = UUID.randomUUID();
        Template t = Template.reconstituer(id, 3, etab, "Carte", Apparence.parDefaut(), StatutTemplate.PUBLIE,
                T0, T0.plusSeconds(5), 7);

        assertThat(t.getTemplateId()).isEqualTo(id);
        assertThat(t.getNumero()).isEqualTo(3);
        assertThat(t.getStatut()).isEqualTo(StatutTemplate.PUBLIE);
        assertThat(t.getModifieLe()).isEqualTo(T0.plusSeconds(5));
        assertThat(t.getVersion()).isEqualTo(7);
    }
}
