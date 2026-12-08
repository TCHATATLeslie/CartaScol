package com.cartascol.image.domain.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CadreTest {

    @Test
    void photoPaysageCoupeeAGaucheEtADroite() {
        // 4000x3000 → on garde toute la hauteur (3000) et une largeur de 2250, centrée
        assertThat(Cadre.centre(4000, 3000)).isEqualTo(new Cadre(875, 0, 2250, 3000));
    }

    @Test
    void photoPortraitTropHauteCoupeeEnHautEtEnBas() {
        // 1080x1920 → largeur 1080, hauteur 1440, centrée verticalement
        assertThat(Cadre.centre(1080, 1920)).isEqualTo(new Cadre(0, 240, 1080, 1440));
    }

    @Test
    void photoDejaAuBonFormatGardeeEntiere() {
        assertThat(Cadre.centre(600, 800)).isEqualTo(new Cadre(0, 0, 600, 800));
    }

    @Test
    void leCadreEstToujoursAuFormat3Sur4() {
        Cadre c = Cadre.centre(3024, 4032);
        assertThat(c.hauteur() * 3).isEqualTo(c.largeur() * 4);
    }

    @Test
    void refuseDesDimensionsNulles() {
        assertThatThrownBy(() -> Cadre.centre(0, 100)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Cadre.centre(100, -1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void tailleMinimaleDUnePhoto() {
        assertThat(FormatPhoto.assezGrande(300, 400)).isTrue();
        assertThat(FormatPhoto.assezGrande(299, 400)).isFalse();
        assertThat(FormatPhoto.assezGrande(300, 399)).isFalse();
    }
}
