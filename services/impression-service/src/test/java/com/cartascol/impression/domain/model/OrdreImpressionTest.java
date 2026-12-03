package com.cartascol.impression.domain.model;

import com.cartascol.impression.domain.exception.DonneeInvalideException;
import com.cartascol.impression.domain.exception.TransitionInterditeException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrdreImpressionTest {

    private static final Instant T0 = Instant.parse("2026-12-03T11:00:00Z");
    private final UUID lot = UUID.randomUUID();
    private final UUID etab = UUID.randomUUID();
    private final UUID imprimeur = UUID.randomUUID();

    private OrdreImpression ordre() {
        return OrdreImpression.pourLot(lot, etab, 30, lot + "/lot.pdf", T0);
    }

    @Test
    void unNouvelOrdreEstAImprimerEtSaCreationEstHistorisee() {
        OrdreImpression o = ordre();

        assertThat(o.getStatut()).isEqualTo(StatutOrdre.A_IMPRIMER);
        assertThat(o.getImprimeurId()).isNull();
        assertThat(o.getVersion()).isZero();
        assertThat(o.creation()).isEqualTo(new ChangementStatut(o.getId(), null, StatutOrdre.A_IMPRIMER,
                OrdreImpression.SYSTEME, T0, "lot généré"));
    }

    @Test
    void refuseUnOrdreIncomplet() {
        assertThatThrownBy(() -> OrdreImpression.pourLot(null, etab, 1, "k", T0))
                .isInstanceOf(DonneeInvalideException.class);
        assertThatThrownBy(() -> OrdreImpression.pourLot(lot, etab, 0, "k", T0))
                .extracting("champ").isEqualTo("nbCartes");
        assertThatThrownBy(() -> OrdreImpression.pourLot(lot, etab, 1, " ", T0))
                .extracting("champ").isEqualTo("cleFichier");
    }

    @Test
    void parcoursNormalJusquALaLivraison() {
        OrdreImpression o = ordre();

        ChangementStatut debut = o.changerStatut(StatutOrdre.EN_COURS, imprimeur, null, T0.plusSeconds(60));
        o.changerStatut(StatutOrdre.IMPRIME, imprimeur, " ", T0.plusSeconds(120));
        ChangementStatut livraison = o.changerStatut(StatutOrdre.LIVRE, imprimeur, "remis au proviseur", T0.plusSeconds(180));

        assertThat(debut.ancien()).isEqualTo(StatutOrdre.A_IMPRIMER);
        assertThat(o.getImprimeurId()).isEqualTo(imprimeur);
        assertThat(o.getStatut()).isEqualTo(StatutOrdre.LIVRE);
        assertThat(o.getModifieLe()).isEqualTo(T0.plusSeconds(180));
        assertThat(livraison.commentaire()).isEqualTo("remis au proviseur");
        assertThat(livraison.auteur()).isEqualTo(imprimeur);
    }

    @Test
    void uneAnomalieDoitEtreExpliqueePuisLOrdreReprend() {
        OrdreImpression o = ordre();
        o.changerStatut(StatutOrdre.EN_COURS, imprimeur, null, T0);

        assertThatThrownBy(() -> o.changerStatut(StatutOrdre.ANOMALIE, imprimeur, "  ", T0))
                .isInstanceOf(DonneeInvalideException.class).extracting("champ").isEqualTo("commentaire");

        o.changerStatut(StatutOrdre.ANOMALIE, imprimeur, "cartes mal coupées", T0);
        assertThat(o.getCommentaire()).isEqualTo("cartes mal coupées");
        o.changerStatut(StatutOrdre.EN_COURS, imprimeur, null, T0);
        assertThat(o.getStatut()).isEqualTo(StatutOrdre.EN_COURS);
        assertThat(o.getCommentaire()).isNull();
    }

    @Test
    void leResponsableResteLePremierImprimeur() {
        OrdreImpression o = ordre();
        o.changerStatut(StatutOrdre.EN_COURS, imprimeur, null, T0);
        o.changerStatut(StatutOrdre.ANOMALIE, imprimeur, "bourrage", T0);
        o.changerStatut(StatutOrdre.EN_COURS, UUID.randomUUID(), null, T0);

        assertThat(o.getImprimeurId()).isEqualTo(imprimeur);
    }

    @Test
    void refuseDeSauterUneEtape() {
        OrdreImpression o = ordre();

        assertThatThrownBy(() -> o.changerStatut(StatutOrdre.LIVRE, imprimeur, null, T0))
                .isInstanceOf(TransitionInterditeException.class)
                .hasMessageContaining("A_IMPRIMER").hasMessageContaining("LIVRE");
        assertThatThrownBy(() -> o.changerStatut(null, imprimeur, null, T0))
                .isInstanceOf(DonneeInvalideException.class);
    }

    @Test
    void unOrdreLivreNeChangePlus() {
        assertThat(StatutOrdre.LIVRE.suivants()).isEmpty();
        assertThat(StatutOrdre.IMPRIME.peutPasserA(StatutOrdre.ANOMALIE)).isTrue();
        assertThat(StatutOrdre.ANOMALIE.peutPasserA(StatutOrdre.LIVRE)).isFalse();
    }

    @Test
    void leCommentaireTropLongEstCoupe() {
        OrdreImpression o = ordre();
        o.changerStatut(StatutOrdre.EN_COURS, imprimeur, null, T0);

        o.changerStatut(StatutOrdre.ANOMALIE, imprimeur, "x".repeat(600), T0);

        assertThat(o.getCommentaire()).hasSize(OrdreImpression.COMMENTAIRE_MAX);
    }

    @Test
    void reconstitueUnOrdreEnregistre() {
        UUID id = UUID.randomUUID();
        OrdreImpression o = OrdreImpression.reconstituer(id, lot, etab, 30, "k", T0, imprimeur, StatutOrdre.IMPRIME,
                null, T0, 3);

        assertThat(o.getId()).isEqualTo(id);
        assertThat(o.getVersion()).isEqualTo(3);
        assertThat(o.getLotId()).isEqualTo(lot);
        assertThat(o.getEtablissementId()).isEqualTo(etab);
        assertThat(o.getNbCartes()).isEqualTo(30);
        assertThat(o.getCleFichier()).isEqualTo("k");
        assertThat(o.getCreeLe()).isEqualTo(T0);
    }
}
