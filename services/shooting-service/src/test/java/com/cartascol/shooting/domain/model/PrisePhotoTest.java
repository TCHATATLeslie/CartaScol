package com.cartascol.shooting.domain.model;

import com.cartascol.shooting.domain.exception.DonneeInvalideException;
import com.cartascol.shooting.domain.exception.TransitionInterditeException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PrisePhotoTest {

    private final UUID eleveId = UUID.randomUUID();
    private final UUID classeId = UUID.randomUUID();
    private final UUID etablissementId = UUID.randomUUID();
    private final UUID image1 = UUID.randomUUID();
    private final UUID operateur = UUID.randomUUID();
    private final Instant maintenant = Instant.parse("2026-12-03T09:00:00Z");

    private PrisePhoto nouvelle() {
        return PrisePhoto.nouvelle(eleveId, classeId, etablissementId, " Fokou Jean ");
    }

    private PrisePhoto aValider() {
        PrisePhoto p = nouvelle();
        p.photoChargee(image1, null);
        p.photoTraitee(image1, true, null);
        return p;
    }

    @Test
    void unEleveImporteAttendSaPhoto() {
        PrisePhoto p = nouvelle();

        assertThat(p.getStatut()).isEqualTo(StatutPhoto.EN_ATTENTE);
        assertThat(p.getNomEleve()).isEqualTo("Fokou Jean");
        assertThat(p.getId()).isNotNull();
        assertThat(p.getVersion()).isZero();
        assertThat(p.getEtablissementId()).isEqualTo(etablissementId);
    }

    @Test
    void refuseUnePriseSansEleveSansClasseOuSansNom() {
        assertThatThrownBy(() -> PrisePhoto.nouvelle(null, classeId, etablissementId, "A"))
                .isInstanceOf(DonneeInvalideException.class);
        assertThatThrownBy(() -> PrisePhoto.nouvelle(eleveId, null, etablissementId, "A"))
                .isInstanceOf(DonneeInvalideException.class);
        assertThatThrownBy(() -> PrisePhoto.nouvelle(eleveId, classeId, etablissementId, " "))
                .isInstanceOf(DonneeInvalideException.class)
                .extracting("champ").isEqualTo("nomEleve");
    }

    @Test
    void couperUnNomTropLong() {
        assertThat(PrisePhoto.nouvelle(eleveId, classeId, etablissementId, "N".repeat(300)).getNomEleve())
                .hasSize(PrisePhoto.NOM_MAX);
    }

    @Test
    void parcoursNormalJusquAValidee() {
        UUID seanceId = UUID.randomUUID();
        PrisePhoto p = nouvelle();

        p.photoChargee(image1, seanceId);
        assertThat(p.getStatut()).isEqualTo(StatutPhoto.CHARGEE);
        assertThat(p.getImageId()).isEqualTo(image1);
        assertThat(p.getSeanceId()).isEqualTo(seanceId);

        assertThat(p.photoTraitee(image1, true, null)).isTrue();
        assertThat(p.getStatut()).isEqualTo(StatutPhoto.A_VALIDER);

        p.valider(operateur, maintenant);
        assertThat(p.getStatut()).isEqualTo(StatutPhoto.VALIDEE);
        assertThat(p.getValidePar()).isEqualTo(operateur);
        assertThat(p.getValideLe()).isEqualTo(maintenant);
    }

    @Test
    void unRejetPermetDeReprendreLaPhoto() {
        PrisePhoto p = aValider();

        p.rejeter(" yeux fermés ");
        assertThat(p.getStatut()).isEqualTo(StatutPhoto.REJETEE);
        assertThat(p.getMotifRejet()).isEqualTo("yeux fermés");

        UUID image2 = UUID.randomUUID();
        p.photoChargee(image2, null);
        assertThat(p.getStatut()).isEqualTo(StatutPhoto.CHARGEE);
        assertThat(p.getImageId()).isEqualTo(image2);
        assertThat(p.getMotifRejet()).isNull();
    }

    @Test
    void unEchecDuTraitementRejetteLaPhotoAvecLaRaison() {
        PrisePhoto p = nouvelle();
        p.photoChargee(image1, null);

        p.photoTraitee(image1, false, "image trop sombre");

        assertThat(p.getStatut()).isEqualTo(StatutPhoto.REJETEE);
        assertThat(p.getMotifRejet()).isEqualTo("traitement automatique impossible : image trop sombre");
    }

    @Test
    void unEchecSansDetailDonneUnMotifGenerique() {
        PrisePhoto p = nouvelle();
        p.photoChargee(image1, null);
        p.photoTraitee(image1, false, null);

        assertThat(p.getMotifRejet()).isEqualTo("traitement automatique impossible");
    }

    @Test
    void ignoreLeTraitementDUneAnciennePhoto() {
        PrisePhoto p = nouvelle();
        p.photoChargee(image1, null);

        assertThat(p.photoTraitee(UUID.randomUUID(), true, null)).isFalse();
        assertThat(p.getStatut()).isEqualTo(StatutPhoto.CHARGEE);
    }

    @Test
    void interditDeValiderUnePhotoPasEncoreTraitee() {
        PrisePhoto p = nouvelle();
        p.photoChargee(image1, null);

        assertThatThrownBy(() -> p.valider(operateur, maintenant))
                .isInstanceOf(TransitionInterditeException.class)
                .hasMessageContaining("CHARGEE");
    }

    @Test
    void interditDeChargerUnePhotoDejaValidee() {
        PrisePhoto p = aValider();
        p.valider(operateur, maintenant);

        assertThatThrownBy(() -> p.photoChargee(UUID.randomUUID(), null))
                .isInstanceOf(TransitionInterditeException.class);
    }

    @Test
    void interditDeRejeterUnePhotoEnAttente() {
        assertThatThrownBy(() -> nouvelle().rejeter("floue")).isInstanceOf(TransitionInterditeException.class);
    }

    @Test
    void interditDeTraiterDeuxFoisLaMemePhoto() {
        PrisePhoto p = aValider();
        assertThatThrownBy(() -> p.photoTraitee(image1, true, null)).isInstanceOf(TransitionInterditeException.class);
    }

    @Test
    void leMotifDeRejetEstObligatoireEtLimiteA300Caracteres() {
        assertThatThrownBy(() -> aValider().rejeter(" ")).isInstanceOf(DonneeInvalideException.class);

        PrisePhoto p = aValider();
        p.rejeter("x".repeat(400));
        assertThat(p.getMotifRejet()).hasSize(PrisePhoto.MOTIF_MAX);
    }

    @Test
    void laValidationExigeUnOperateurEtUneImage() {
        assertThatThrownBy(() -> aValider().valider(null, maintenant)).isInstanceOf(DonneeInvalideException.class);
        assertThatThrownBy(() -> nouvelle().photoChargee(null, null)).isInstanceOf(DonneeInvalideException.class);
    }

    @Test
    void reconstitueUnePriseSansChangerSesDonnees() {
        UUID id = UUID.randomUUID();
        PrisePhoto p = PrisePhoto.reconstituer(id, eleveId, classeId, etablissementId, "A B", null, image1,
                StatutPhoto.A_VALIDER, null, null, null, 4);

        assertThat(p.getId()).isEqualTo(id);
        assertThat(p.getVersion()).isEqualTo(4);
        assertThat(p.getStatut()).isEqualTo(StatutPhoto.A_VALIDER);
    }
}
