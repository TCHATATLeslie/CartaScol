package com.cartascol.events;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PayloadsTest {

    private final UUID id = UUID.randomUUID();

    @Test
    void elevesImportes_contientLesEleves() {
        var eleve = new ElevesImportes.EleveImporte(id, id, "E2026-0042", "MBARGA", "Alice");
        var payload = new ElevesImportes(id, id, List.of(eleve));

        assertThat(payload.eleves()).singleElement()
                .extracting(ElevesImportes.EleveImporte::matricule).isEqualTo("E2026-0042");
    }

    @Test
    void photoChargee_etPhotoTraitee_portentLImage() {
        assertThat(new PhotoChargee(id, id, id, "photos-brutes/a.jpg").cleBrute()).endsWith(".jpg");
        assertThat(new PhotoTraitee(id, id, false, null, null, "aucun visage").succes()).isFalse();
    }

    @Test
    void photoValidee_porteLeValidateur() {
        assertThat(new PhotoValidee(id, id, id, id, id).validePar()).isEqualTo(id);
    }

    @Test
    void topics_correspondentAuxNomsKafka() {
        assertThat(List.of(Topics.ELEVES_IMPORTES, Topics.PHOTO_CHARGEE, Topics.PHOTO_TRAITEE,
                Topics.PHOTO_VALIDEE, Topics.LOT_GENERE))
                .containsExactly("eleves.importes", "photo.chargee", "photo.traitee", "photo.validee", "lot.genere");
    }
}
