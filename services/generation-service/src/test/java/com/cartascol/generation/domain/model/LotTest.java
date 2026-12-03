package com.cartascol.generation.domain.model;

import com.cartascol.generation.domain.exception.DonneeInvalideException;
import com.cartascol.generation.domain.exception.TransitionInterditeException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LotTest {

    private static final Instant T0 = Instant.parse("2026-12-03T10:00:00Z");
    private final UUID etab = UUID.randomUUID();
    private final Set<UUID> classes = Set.of(UUID.randomUUID());

    private Lot lot(int nbCartes) {
        return Lot.demander(etab, " Lycée de Douala ", classes, FormatLot.PDF, nbCartes, UUID.randomUUID(), T0);
    }

    private Carte carte(Lot lot) {
        return Carte.pour(lot.getId(), new EleveAvecPhoto(UUID.randomUUID(), etab, UUID.randomUUID(), "M1", "Fokou",
                "Jean", UUID.randomUUID()), "2026-2027");
    }

    @Test
    void unNouveauLotEstEnAttenteAvecLeModeleStandard() {
        Lot l = lot(3);

        assertThat(l.getStatut()).isEqualTo(StatutLot.EN_ATTENTE);
        assertThat(l.getNomEtablissement()).isEqualTo("Lycée de Douala");
        assertThat(l.getTemplateId()).isEqualTo("standard");
        assertThat(l.getTemplateVersion()).isEqualTo(1);
        assertThat(l.cleFichierPrevue()).isEqualTo(l.getId() + "/lot.pdf");
        assertThat(l.pourcentage()).isZero();
    }

    @Test
    void refuseUneDemandeIncomplete() {
        assertThatThrownBy(() -> Lot.demander(null, "L", classes, FormatLot.PDF, 1, null, T0))
                .extracting("champ").isEqualTo("etablissementId");
        assertThatThrownBy(() -> Lot.demander(etab, " ", classes, FormatLot.PDF, 1, null, T0))
                .extracting("champ").isEqualTo("nomEtablissement");
        assertThatThrownBy(() -> Lot.demander(etab, "L", Set.of(), FormatLot.PDF, 1, null, T0))
                .extracting("champ").isEqualTo("classeIds");
        assertThatThrownBy(() -> Lot.demander(etab, "L", classes, null, 1, null, T0))
                .extracting("champ").isEqualTo("format");
    }

    @Test
    void refuseUnLotSansAucunElevePret() {
        assertThatThrownBy(() -> lot(0))
                .isInstanceOf(DonneeInvalideException.class)
                .hasMessageContaining("photo validée");
    }

    @Test
    void verifieLAnneeScolaire() {
        assertThatCode(() -> Lot.verifierAnnee("2026-2027")).doesNotThrowAnyException();
        for (String mauvaise : new String[]{null, "2026", "2026-2028", "26-27", "2026/2027"}) {
            assertThatThrownBy(() -> Lot.verifierAnnee(mauvaise)).isInstanceOf(DonneeInvalideException.class);
        }
    }

    @Test
    void suitLaProgressionPuisSeTermine() {
        Lot l = lot(2);
        Carte a = carte(l);
        Carte b = carte(l);
        l.demarrer();
        a.generee();
        l.carteTraitee();
        assertThat(l.pourcentage()).isEqualTo(50);
        b.echec();
        l.carteTraitee();

        l.terminer(List.of(a, b), l.cleFichierPrevue(), T0.plusSeconds(60));

        assertThat(l.getStatut()).isEqualTo(StatutLot.GENERE);
        assertThat(l.getCleFichier()).isEqualTo(l.cleFichierPrevue());
        assertThat(l.getTermineLe()).isEqualTo(T0.plusSeconds(60));
        assertThat(l.estTermine()).isTrue();
    }

    @Test
    void echecSiAucuneCarteNAPuEtreProduite() {
        Lot l = lot(1);
        Carte a = carte(l);
        l.demarrer();
        a.echec();
        l.carteTraitee();

        l.terminer(List.of(a), "x", T0);

        assertThat(l.getStatut()).isEqualTo(StatutLot.ECHEC);
        assertThat(l.getCleFichier()).isNull();
    }

    @Test
    void onNeTerminePasAvantLaDerniereCarte() {
        Lot l = lot(2);
        l.demarrer();
        l.carteTraitee();

        assertThatThrownBy(() -> l.terminer(List.of(), "x", T0))
                .isInstanceOf(TransitionInterditeException.class)
                .hasMessageContaining("1 cartes");
    }

    @Test
    void neCompteJamaisPlusDeCartesQueLeLotNEnContient() {
        Lot l = lot(1);
        l.demarrer();
        l.carteTraitee();

        assertThatThrownBy(l::carteTraitee).isInstanceOf(TransitionInterditeException.class);
    }

    @Test
    void unRedemarrageRemetLaProgressionAZero() {
        Lot l = lot(2);
        l.demarrer();
        l.carteTraitee();
        l.demarrer();

        assertThat(l.getNbTachesFinies()).isZero();
    }

    @Test
    void transitionsInterdites() {
        Lot l = lot(1);
        assertThatThrownBy(l::carteTraitee).isInstanceOf(TransitionInterditeException.class);

        l.demarrer();
        l.carteTraitee();
        l.terminer(List.of(), "x", T0);
        assertThatThrownBy(l::demarrer).isInstanceOf(TransitionInterditeException.class);
    }

    @Test
    void reconstitueUnLotEnregistre() {
        UUID id = UUID.randomUUID();
        Lot l = Lot.reconstituer(id, etab, "L", classes, "standard", 1, FormatLot.PNG, 5, null, T0, 2,
                StatutLot.EN_COURS, null, null);

        assertThat(l.getId()).isEqualTo(id);
        assertThat(l.cleFichierPrevue()).endsWith("/lot.zip");
        assertThat(l.getClasseIds()).isEqualTo(classes);
        assertThat(l.getCreeLe()).isEqualTo(T0);
        assertThat(l.getDemandePar()).isNull();
        assertThat(l.getEtablissementId()).isEqualTo(etab);
        assertThat(l.pourcentage()).isEqualTo(40);
    }
}
