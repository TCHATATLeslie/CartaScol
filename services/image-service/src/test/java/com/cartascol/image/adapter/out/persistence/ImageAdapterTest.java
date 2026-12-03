package com.cartascol.image.adapter.out.persistence;

import com.cartascol.image.domain.model.Image;
import com.cartascol.image.domain.model.StatutImage;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Vérifie l'adaptateur sur un vrai PostgreSQL (Testcontainers) avec le schéma Flyway V1. */
@DataJpaTest(properties = {"spring.cloud.config.enabled=false", "spring.jpa.hibernate.ddl-auto=validate"})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(ImageAdapter.class)
@Testcontainers(disabledWithoutDocker = true)
// Pas de transaction de test englobante : chaque enregistrer() valide sa propre transaction, comme en vrai
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class ImageAdapterTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void base(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired ImageAdapter images;

    private final Instant recu = Instant.now().truncatedTo(ChronoUnit.MILLIS);

    @Test
    void enregistreEtRelitUneImageRecue() {
        UUID seance = UUID.randomUUID();
        Image i = Image.recue(UUID.randomUUID(), UUID.randomUUID(), seance, 3000, 4000, "jpg", recu);

        images.enregistrer(i);
        Image relue = images.trouver(i.getId()).orElseThrow();

        assertThat(relue.getStatut()).isEqualTo(StatutImage.RECU);
        assertThat(relue.getCleBrute()).isEqualTo(i.getCleBrute());
        assertThat(relue.getSeanceId()).isEqualTo(seance);
        assertThat(relue.getLargeur()).isEqualTo(3000);
        assertThat(relue.getRecuLe()).isEqualTo(recu);
        assertThat(relue.getScoreQualite()).isNull();
    }

    @Test
    void metAJourLeTraitementEtGardeLeScoreATroisDecimales() {
        Image i = Image.recue(UUID.randomUUID(), UUID.randomUUID(), null, 600, 800, "png", recu);
        images.enregistrer(i);

        i.demarrerTraitement();
        images.enregistrer(i);
        assertThat(images.trouver(i.getId()).orElseThrow().getNbTentatives()).isEqualTo(1);

        i.traitee(i.cleTraiteePrevue(), 0.8765, recu.plusSeconds(3));
        images.enregistrer(i);
        Image relue = images.trouver(i.getId()).orElseThrow();

        assertThat(relue.getStatut()).isEqualTo(StatutImage.TRAITE);
        assertThat(relue.getScoreQualite()).isEqualTo(0.877);
        assertThat(relue.getCleTraitee()).endsWith(".png");
        assertThat(relue.getTraiteLe()).isEqualTo(recu.plusSeconds(3));
    }

    @Test
    void enregistreUnEchec() {
        Image i = Image.recue(UUID.randomUUID(), UUID.randomUUID(), null, 600, 800, "png", recu);
        i.demarrerTraitement();
        i.echec("image illisible", recu);
        images.enregistrer(i);

        assertThat(images.trouver(i.getId()).orElseThrow().getErreur()).isEqualTo("image illisible");
        assertThat(images.trouver(UUID.randomUUID())).isEmpty();
    }
}
