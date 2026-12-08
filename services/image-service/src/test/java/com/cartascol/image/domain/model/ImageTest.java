package com.cartascol.image.domain.model;

import com.cartascol.image.domain.exception.DonneeInvalideException;
import com.cartascol.image.domain.exception.TransitionInterditeException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ImageTest {

    private static final Instant T0 = Instant.parse("2026-12-03T08:00:00Z");
    private final UUID eleve = UUID.randomUUID();
    private final UUID etab = UUID.randomUUID();

    private Image recue() {
        return Image.recue(eleve, etab, null, 3000, 4000, "jpg", T0);
    }

    @Test
    void unePhotoRecueEstRangeeParEtablissementPuisParEleve() {
        Image i = recue();

        assertThat(i.getStatut()).isEqualTo(StatutImage.RECU);
        assertThat(i.getCleBrute()).isEqualTo(etab + "/" + eleve + "/" + i.getId() + ".jpg");
        assertThat(i.cleTraiteePrevue()).isEqualTo(etab + "/" + eleve + "/" + i.getId() + ".png");
        assertThat(i.getNbTentatives()).isZero();
        assertThat(i.estTerminee()).isFalse();
    }

    @Test
    void refuseUnePhotoSansEleveNiEtablissement() {
        assertThatThrownBy(() -> Image.recue(null, etab, null, 10, 10, "jpg", T0))
                .isInstanceOf(DonneeInvalideException.class).extracting("champ").isEqualTo("eleveId");
        assertThatThrownBy(() -> Image.recue(eleve, null, null, 10, 10, "jpg", T0))
                .isInstanceOf(DonneeInvalideException.class).extracting("champ").isEqualTo("etablissementId");
        assertThatThrownBy(() -> Image.recue(eleve, etab, null, 0, 10, "jpg", T0))
                .isInstanceOf(DonneeInvalideException.class);
    }

    @Test
    void traitementReussi() {
        Image i = recue();
        i.demarrerTraitement();
        i.traitee(i.cleTraiteePrevue(), 0.87654, T0.plusSeconds(2));

        assertThat(i.getStatut()).isEqualTo(StatutImage.TRAITE);
        assertThat(i.getScoreQualite()).isEqualTo(0.877);
        assertThat(i.getTraiteLe()).isEqualTo(T0.plusSeconds(2));
        assertThat(i.getNbTentatives()).isEqualTo(1);
        assertThat(i.estTerminee()).isTrue();
    }

    @Test
    void unNouvelEssaiCompteLesTentatives() {
        Image i = recue();
        i.demarrerTraitement();
        i.demarrerTraitement();

        assertThat(i.getNbTentatives()).isEqualTo(2);
        assertThat(i.getStatut()).isEqualTo(StatutImage.EN_COURS);
    }

    @Test
    void echecAvecUneRaisonTronquee() {
        Image i = recue();
        i.demarrerTraitement();
        i.echec("x".repeat(400), T0);

        assertThat(i.getStatut()).isEqualTo(StatutImage.ECHEC);
        assertThat(i.getErreur()).hasSize(Image.ERREUR_MAX);
    }

    @Test
    void echecSansRaison() {
        Image i = recue();
        i.demarrerTraitement();
        i.echec(" ", T0);

        assertThat(i.getErreur()).isEqualTo("erreur inconnue");
    }

    @Test
    void onNeTermineQuUnTraitementEnCours() {
        Image i = recue();

        assertThatThrownBy(() -> i.traitee("k", 0.5, T0)).isInstanceOf(TransitionInterditeException.class);
        assertThatThrownBy(() -> i.echec("e", T0)).isInstanceOf(TransitionInterditeException.class);
    }

    @Test
    void onNeRecommencePasUnTraitementTermine() {
        Image i = recue();
        i.demarrerTraitement();
        i.traitee("k", 0.5, T0);

        assertThatThrownBy(i::demarrerTraitement).isInstanceOf(TransitionInterditeException.class);
    }

    @Test
    void leScoreEstEntre0Et1() {
        Image i = recue();
        i.demarrerTraitement();

        assertThatThrownBy(() -> i.traitee("k", 1.2, T0)).isInstanceOf(DonneeInvalideException.class);
    }

    @Test
    void reconstitueUneImageEnregistree() {
        UUID id = UUID.randomUUID();
        Image i = Image.reconstituer(id, eleve, null, etab, "a/b/c.jpg", 300, 400, T0, StatutImage.ECHEC, null,
                null, "illisible", 3, T0);

        assertThat(i.getId()).isEqualTo(id);
        assertThat(i.getNbTentatives()).isEqualTo(3);
        assertThat(i.getErreur()).isEqualTo("illisible");
        assertThat(i.getRecuLe()).isEqualTo(T0);
        assertThat(i.getLargeur()).isEqualTo(300);
        assertThat(i.getHauteur()).isEqualTo(400);
        assertThat(i.getSeanceId()).isNull();
        assertThat(i.getCleTraitee()).isNull();
    }
}
