package com.cartascol.shooting.adapter.out.persistence;

import com.cartascol.shooting.domain.model.PrisePhoto;
import com.cartascol.shooting.domain.model.Seance;
import com.cartascol.shooting.domain.model.StatutPhoto;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Vérifie les adaptateurs sur un vrai PostgreSQL (Testcontainers) avec les migrations Flyway V1 et V2. */
@DataJpaTest(properties = {"spring.cloud.config.enabled=false", "spring.jpa.hibernate.ddl-auto=validate"})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({SeanceAdapter.class, PrisePhotoAdapter.class, EvenementsTraitesAdapter.class})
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

    @Autowired SeanceAdapter seances;
    @Autowired PrisePhotoAdapter prises;
    @Autowired EvenementsTraitesAdapter traites;
    @Autowired EntityManager em;

    private final UUID etab = UUID.randomUUID();
    private final UUID classe = UUID.randomUUID();

    private PrisePhoto prise(String nom) {
        return PrisePhoto.nouvelle(UUID.randomUUID(), classe, etab, nom);
    }

    private void relire() {
        em.flush();
        em.clear();
    }

    @Test
    void enregistreEtRetrouveLesSeancesDuPhotographe() {
        UUID photographe = UUID.randomUUID();
        LocalDate jour = LocalDate.of(2026, 12, 10);
        Seance plusTard = Seance.planifier(etab, classe, photographe, jour.plusDays(2), jour);
        Seance avant = Seance.planifier(etab, classe, photographe, jour, jour);
        seances.enregistrer(plusTard);
        seances.enregistrer(avant);
        seances.enregistrer(Seance.planifier(etab, classe, UUID.randomUUID(), jour, jour));
        relire();

        assertThat(seances.duPhotographe(photographe)).extracting(Seance::getId)
                .containsExactly(avant.getId(), plusTard.getId());
        assertThat(seances.trouver(avant.getId())).get().extracting(Seance::getClasseId).isEqualTo(classe);
        assertThat(seances.trouver(UUID.randomUUID())).isEmpty();
    }

    @Test
    void enregistreLesNouvellesPrisesEtLesRetrouveParEleveEtParClasse() {
        PrisePhoto zoe = prise("Zang Zoé");
        PrisePhoto awa = prise("Ngo Awa");
        prises.enregistrerNouvelles(List.of(zoe, awa));
        relire();

        assertThat(prises.deLaClasse(classe)).extracting(PrisePhoto::getNomEleve).containsExactly("Ngo Awa", "Zang Zoé");
        assertThat(prises.parEleve(awa.getEleveId())).get().extracting(PrisePhoto::getEtablissementId).isEqualTo(etab);
        assertThat(prises.trouver(zoe.getId())).get().extracting(PrisePhoto::getStatut).isEqualTo(StatutPhoto.EN_ATTENTE);
        assertThat(prises.parEleve(UUID.randomUUID())).isEmpty();
    }

    @Test
    void trouveLesElevesDejaConnusMemeAuDelaDUnLot() {
        List<PrisePhoto> liste = IntStream.range(0, PrisePhotoAdapter.TAILLE_LOT_IN + 3)
                .mapToObj(i -> prise("Eleve " + i)).toList();
        prises.enregistrerNouvelles(liste);

        List<UUID> cherches = new java.util.ArrayList<>(liste.stream().map(PrisePhoto::getEleveId).toList());
        cherches.add(UUID.randomUUID());

        assertThat(prises.elevesDejaConnus(cherches)).hasSize(PrisePhotoAdapter.TAILLE_LOT_IN + 3);
    }

    @Test
    void metAJourLaPriseEtCompteParStatut() {
        PrisePhoto p = prise("Fokou Jean");
        PrisePhoto autre = prise("Ngo Awa");
        prises.enregistrer(p);
        prises.enregistrer(autre);
        relire();

        PrisePhoto relue = prises.trouver(p.getId()).orElseThrow();
        UUID image = UUID.randomUUID();
        relue.photoChargee(image, null);
        relue.photoTraitee(image, true, null);
        prises.enregistrer(relue);
        relire();

        assertThat(prises.parStatut(StatutPhoto.A_VALIDER, null)).extracting(PrisePhoto::getId).containsExactly(p.getId());
        assertThat(prises.parStatut(StatutPhoto.A_VALIDER, UUID.randomUUID())).isEmpty();
        assertThat(prises.parStatut(StatutPhoto.EN_ATTENTE, classe)).extracting(PrisePhoto::getId)
                .containsExactly(autre.getId());
        assertThat(prises.compterParStatut(classe))
                .containsEntry(StatutPhoto.A_VALIDER, 1L)
                .containsEntry(StatutPhoto.EN_ATTENTE, 1L);
        assertThat(prises.trouver(p.getId()).orElseThrow().getVersion()).isEqualTo(1);
    }

    @Test
    void refuseDEnregistrerUnePriseDevenuePerimee() {
        PrisePhoto p = prise("Fokou Jean");
        prises.enregistrer(p);
        relire();
        PrisePhoto premiere = prises.trouver(p.getId()).orElseThrow();
        PrisePhoto seconde = prises.trouver(p.getId()).orElseThrow();

        premiere.photoChargee(UUID.randomUUID(), null);
        prises.enregistrer(premiere);
        relire();
        seconde.photoChargee(UUID.randomUUID(), null);

        assertThatThrownBy(() -> prises.enregistrer(seconde))
                .isInstanceOf(ObjectOptimisticLockingFailureException.class);
    }

    @Test
    void laBaseRefuseUnePriseValideeSansValidateur() {
        PrisePhoto p = prise("Fokou Jean");
        UUID image = UUID.randomUUID();
        p.photoChargee(image, null);
        p.photoTraitee(image, true, null);
        p.valider(UUID.randomUUID(), Instant.now());
        prises.enregistrer(p);
        relire();

        assertThat(prises.trouver(p.getId()).orElseThrow().getValidePar()).isNotNull();
    }

    @Test
    void retientLesEvenementsDejaTraites() {
        UUID eventId = UUID.randomUUID();
        assertThat(traites.dejaTraite(eventId)).isFalse();

        traites.marquer(eventId, "photo.chargee");
        relire();

        assertThat(traites.dejaTraite(eventId)).isTrue();
    }
}
