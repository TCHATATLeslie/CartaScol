package com.cartascol.generation.adapter.out.persistence;

import com.cartascol.events.ElevesImportes;
import com.cartascol.generation.domain.model.Carte;
import com.cartascol.generation.domain.model.EleveAvecPhoto;
import com.cartascol.generation.domain.model.FormatLot;
import com.cartascol.generation.domain.model.Lot;
import com.cartascol.generation.domain.model.StatutCarte;
import com.cartascol.generation.domain.model.StatutLot;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Vérifie les adaptateurs sur un vrai PostgreSQL (Testcontainers) avec les migrations Flyway V1 et V2. */
@DataJpaTest(properties = {"spring.cloud.config.enabled=false", "spring.jpa.hibernate.ddl-auto=validate"})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({LotAdapter.class, ElevesPretsAdapter.class, EvenementsTraitesAdapter.class})
@Testcontainers(disabledWithoutDocker = true)
class PersistenceAdaptersTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void base(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired LotAdapter lots;
    @Autowired ElevesPretsAdapter eleves;
    @Autowired EvenementsTraitesAdapter traites;

    private final UUID etab = UUID.randomUUID();
    private final UUID sixiemeA = UUID.randomUUID();
    private final UUID cinquiemeB = UUID.randomUUID();
    private final Instant maintenant = Instant.now().truncatedTo(ChronoUnit.MILLIS);

    private ElevesImportes.EleveImporte eleve(UUID id, UUID classe, String matricule, String nom) {
        return new ElevesImportes.EleveImporte(id, classe, matricule, nom, "Jean");
    }

    @Test
    void neRetientQueLesElevesAvecUnePhotoValidee() {
        UUID zoe = UUID.randomUUID();
        UUID awa = UUID.randomUUID();
        UUID paul = UUID.randomUUID();
        eleves.ajouterSiAbsents(etab, List.of(eleve(zoe, sixiemeA, "M1", "Zang"), eleve(awa, sixiemeA, "M2", "Ngo"),
                eleve(paul, cinquiemeB, "M3", "Abena")));
        eleves.ajouterSiAbsents(etab, List.of(eleve(zoe, sixiemeA, "M1", "Zang"))); // déjà connu : ignoré
        eleves.ajouterSiAbsents(etab, List.of());

        assertThat(eleves.attacherPhoto(zoe, UUID.randomUUID())).isTrue();
        assertThat(eleves.attacherPhoto(awa, UUID.randomUUID())).isTrue();
        assertThat(eleves.attacherPhoto(paul, UUID.randomUUID())).isTrue();
        assertThat(eleves.attacherPhoto(UUID.randomUUID(), UUID.randomUUID())).isFalse();

        assertThat(eleves.prets(etab, Set.of(sixiemeA))).extracting(EleveAvecPhoto::nom).containsExactly("Ngo", "Zang");
        assertThat(eleves.prets(etab, Set.of(sixiemeA, cinquiemeB))).hasSize(3);
        assertThat(eleves.prets(UUID.randomUUID(), Set.of(sixiemeA))).isEmpty();
    }

    @Test
    void unEleveSansPhotoNEstPasPret() {
        UUID sansPhoto = UUID.randomUUID();
        eleves.ajouterSiAbsents(etab, List.of(eleve(sansPhoto, sixiemeA, "M9", "Kamdem")));

        assertThat(eleves.prets(etab, Set.of(sixiemeA))).isEmpty();
    }

    @Test
    void creeUnLotAvecSesCartesEtSuitLaProgression() {
        Lot lot = Lot.demander(etab, "Lycée de Douala", Set.of(sixiemeA, cinquiemeB), FormatLot.PNG, 2,
                UUID.randomUUID(), maintenant);
        Carte zoe = Carte.pour(lot.getId(), new EleveAvecPhoto(UUID.randomUUID(), etab, sixiemeA, "M1", "Zang", "Zoé",
                UUID.randomUUID()), "2026-2027");
        Carte awa = Carte.pour(lot.getId(), new EleveAvecPhoto(UUID.randomUUID(), etab, sixiemeA, "M2", "Ngo", "Awa",
                UUID.randomUUID()), "2026-2027");
        lots.creer(lot, List.of(zoe, awa));

        Lot relu = lots.trouver(lot.getId()).orElseThrow();
        assertThat(relu.getClasseIds()).containsExactlyInAnyOrder(sixiemeA, cinquiemeB);
        assertThat(relu.getNomEtablissement()).isEqualTo("Lycée de Douala");
        assertThat(relu.getCreeLe()).isEqualTo(maintenant);
        assertThat(lots.cartes(lot.getId())).extracting(Carte::getMatricule).containsExactly("M2", "M1");
        assertThat(lots.cartes(lot.getId()).get(0).getImageId()).isEqualTo(awa.getImageId());

        relu.demarrer();
        lots.enregistrer(relu);
        awa.generee();
        relu.carteTraitee();
        lots.enregistrerAvancement(relu, awa);
        zoe.echec();
        relu.carteTraitee();
        lots.enregistrerAvancement(relu, zoe);
        relu.terminer(List.of(awa, zoe), relu.cleFichierPrevue(), maintenant);
        lots.enregistrer(relu);

        Lot fini = lots.trouver(lot.getId()).orElseThrow();
        assertThat(fini.getStatut()).isEqualTo(StatutLot.GENERE);
        assertThat(fini.getNbTachesFinies()).isEqualTo(2);
        assertThat(fini.getCleFichier()).endsWith("/lot.zip");
        assertThat(lots.cartes(lot.getId())).extracting(Carte::getStatut)
                .containsExactly(StatutCarte.GENEREE, StatutCarte.ECHEC);
        assertThat(lots.deLEtablissement(etab)).extracting(Lot::getId).containsExactly(lot.getId());
        assertThat(lots.trouver(UUID.randomUUID())).isEmpty();
    }

    @Test
    void retientLesEvenementsDejaTraites() {
        UUID eventId = UUID.randomUUID();
        assertThat(traites.dejaTraite(eventId)).isFalse();

        traites.marquer(eventId, "photo.validee");

        assertThat(traites.dejaTraite(eventId)).isTrue();
    }
}
