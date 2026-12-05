package com.cartascol.template.domain.model;

import com.cartascol.template.domain.exception.DonneeInvalideException;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ApparenceTest {

    private static final Set<ChampCarte> CHAMPS = EnumSet.of(ChampCarte.NOM_COMPLET, ChampCarte.MATRICULE);

    @Test
    void normaliseLesCouleursEtLeLogo() {
        Apparence a = new Apparence(" #00a3e0 ", "#ffffff", Orientation.PORTRAIT, CHAMPS, false, "  logos/lycee.png ");

        assertThat(a.couleurFond()).isEqualTo("#00A3E0");
        assertThat(a.couleurTexte()).isEqualTo("#FFFFFF");
        assertThat(a.cleLogo()).isEqualTo("logos/lycee.png");
        assertThat(a.orientation()).isEqualTo(Orientation.PORTRAIT);
        assertThat(a.qrCodeMatricule()).isFalse();
    }

    @Test
    void unLogoVideDevientAbsent() {
        assertThat(new Apparence("#000000", "#FFFFFF", Orientation.PAYSAGE, CHAMPS, true, "  ").cleLogo()).isNull();
    }

    @Test
    void refuseUneCouleurMalFormee() {
        assertThatThrownBy(() -> new Apparence("bleu", "#FFFFFF", Orientation.PAYSAGE, CHAMPS, true, null))
                .isInstanceOf(DonneeInvalideException.class).extracting("champ").isEqualTo("couleurFond");
        assertThatThrownBy(() -> new Apparence("#FFFFFF", null, Orientation.PAYSAGE, CHAMPS, true, null))
                .extracting("champ").isEqualTo("couleurTexte");
    }

    @Test
    void refuseUnTexteDeLaMemeCouleurQueLeFond() {
        assertThatThrownBy(() -> new Apparence("#ffffff", "#FFFFFF", Orientation.PAYSAGE, CHAMPS, true, null))
                .extracting("champ").isEqualTo("couleurTexte");
    }

    @Test
    void exigeUneOrientationEtAuMoinsUnChamp() {
        assertThatThrownBy(() -> new Apparence("#000000", "#FFFFFF", null, CHAMPS, true, null))
                .extracting("champ").isEqualTo("orientation");
        assertThatThrownBy(() -> new Apparence("#000000", "#FFFFFF", Orientation.PAYSAGE, Set.of(), true, null))
                .extracting("champ").isEqualTo("champs");
        assertThatThrownBy(() -> new Apparence("#000000", "#FFFFFF", Orientation.PAYSAGE, null, true, null))
                .extracting("champ").isEqualTo("champs");
    }

    @Test
    void lesChampsNeSontPlusModifiablesApresConstruction() {
        Set<ChampCarte> champs = EnumSet.of(ChampCarte.MATRICULE);
        Apparence a = new Apparence("#000000", "#FFFFFF", Orientation.PAYSAGE, champs, true, null);
        champs.add(ChampCarte.CLASSE);

        assertThat(a.champs()).containsExactly(ChampCarte.MATRICULE);
        assertThatThrownBy(() -> a.champs().add(ChampCarte.CLASSE)).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void lApparenceParDefautPeutEtrePubliee() {
        Apparence a = Apparence.parDefaut();

        assertThat(a.champs()).containsAll(Template.CHAMPS_OBLIGATOIRES);
        assertThat(a.qrCodeMatricule()).isTrue();
        assertThat(a.orientation()).isEqualTo(Orientation.PAYSAGE);
    }
}
