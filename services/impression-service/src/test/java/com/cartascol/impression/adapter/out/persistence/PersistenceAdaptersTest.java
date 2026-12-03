package com.cartascol.impression.adapter.out.persistence;

import com.cartascol.impression.domain.model.ChangementStatut;
import com.cartascol.impression.domain.model.OrdreImpression;
import com.cartascol.impression.domain.model.StatutOrdre;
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
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Vérifie les adaptateurs sur un vrai PostgreSQL (Testcontainers) avec le schéma Flyway V1. */
@DataJpaTest(properties = {"spring.cloud.config.enabled=false", "spring.jpa.hibernate.ddl-auto=validate"})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({OrdreAdapter.class, EvenementsTraitesAdapter.class})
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

    @Autowired OrdreAdapter ordres;
    @Autowired EvenementsTraitesAdapter traites;
    @Autowired EntityManager em;

    private final UUID etab = UUID.randomUUID();
    private final UUID imprimeur = UUID.randomUUID();
    private final Instant t0 = Instant.now().truncatedTo(ChronoUnit.MILLIS);

    private OrdreImpression creer(UUID etablissement, Instant quand) {
        OrdreImpression o = OrdreImpression.pourLot(UUID.randomUUID(), etablissement, 30, "lot/lot.pdf", quand);
        ordres.creer(o, o.creation());
        return o;
    }

    private void relire() {
        em.flush();
        em.clear();
    }

    @Test
    void creeUnOrdreAvecSaPremiereLigneDHistorique() {
        OrdreImpression o = creer(etab, t0);
        relire();

        OrdreImpression relu = ordres.trouver(o.getId()).orElseThrow();
        assertThat(relu.getStatut()).isEqualTo(StatutOrdre.A_IMPRIMER);
        assertThat(relu.getCreeLe()).isEqualTo(t0);
        assertThat(ordres.existePourLot(o.getLotId())).isTrue();
        assertThat(ordres.existePourLot(UUID.randomUUID())).isFalse();
        assertThat(ordres.historique(o.getId())).containsExactly(o.creation());
        assertThat(ordres.trouver(UUID.randomUUID())).isEmpty();
    }

    @Test
    void enregistreLesChangementsEtLeurHistorique() {
        OrdreImpression o = creer(etab, t0);
        relire();

        OrdreImpression relu = ordres.trouver(o.getId()).orElseThrow();
        ChangementStatut debut = relu.changerStatut(StatutOrdre.EN_COURS, imprimeur, null, t0.plusSeconds(1));
        ordres.enregistrer(relu, debut);
        relire();
        OrdreImpression encore = ordres.trouver(o.getId()).orElseThrow();
        ChangementStatut anomalie = encore.changerStatut(StatutOrdre.ANOMALIE, imprimeur, "bourrage", t0.plusSeconds(2));
        ordres.enregistrer(encore, anomalie);
        relire();

        OrdreImpression fin = ordres.trouver(o.getId()).orElseThrow();
        assertThat(fin.getStatut()).isEqualTo(StatutOrdre.ANOMALIE);
        assertThat(fin.getImprimeurId()).isEqualTo(imprimeur);
        assertThat(fin.getCommentaire()).isEqualTo("bourrage");
        assertThat(fin.getVersion()).isEqualTo(2);
        assertThat(ordres.historique(o.getId())).extracting(ChangementStatut::nouveau)
                .containsExactly(StatutOrdre.A_IMPRIMER, StatutOrdre.EN_COURS, StatutOrdre.ANOMALIE);
    }

    @Test
    void refuseUnOrdreDevenuPerime() {
        OrdreImpression o = creer(etab, t0);
        relire();
        OrdreImpression premier = ordres.trouver(o.getId()).orElseThrow();
        OrdreImpression second = ordres.trouver(o.getId()).orElseThrow();

        ordres.enregistrer(premier, premier.changerStatut(StatutOrdre.EN_COURS, imprimeur, null, t0));
        relire();
        ChangementStatut tardif = second.changerStatut(StatutOrdre.EN_COURS, UUID.randomUUID(), null, t0);

        assertThatThrownBy(() -> ordres.enregistrer(second, tardif))
                .isInstanceOf(ObjectOptimisticLockingFailureException.class);
    }

    @Test
    void filtreParStatutEtParEtablissementDuPlusAncienAuPlusRecent() {
        OrdreImpression recent = creer(etab, t0.plusSeconds(10));
        OrdreImpression ancien = creer(etab, t0);
        OrdreImpression autre = creer(UUID.randomUUID(), t0);
        ordres.enregistrer(autre, autre.changerStatut(StatutOrdre.EN_COURS, imprimeur, null, t0));
        relire();

        assertThat(ordres.lister(null, etab)).extracting(OrdreImpression::getId)
                .containsExactly(ancien.getId(), recent.getId());
        assertThat(ordres.lister(StatutOrdre.EN_COURS, null)).extracting(OrdreImpression::getId)
                .contains(autre.getId()).doesNotContain(ancien.getId());
        assertThat(ordres.lister(StatutOrdre.EN_COURS, etab)).isEmpty();
    }

    @Test
    void retientLesEvenementsDejaTraites() {
        UUID eventId = UUID.randomUUID();
        assertThat(traites.dejaTraite(eventId)).isFalse();

        traites.marquer(eventId, "lot.genere");
        relire();

        assertThat(traites.dejaTraite(eventId)).isTrue();
    }
}
