package com.cartascol.etablissement.adapter.out.persistence;

import com.cartascol.etablissement.domain.model.Classe;
import com.cartascol.etablissement.domain.model.Eleve;
import com.cartascol.etablissement.domain.model.ErreurLigne;
import com.cartascol.etablissement.domain.model.Etablissement;
import com.cartascol.etablissement.domain.model.PageEleves;
import com.cartascol.etablissement.domain.model.RapportImport;
import com.cartascol.etablissement.domain.model.StatutImport;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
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
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/** Vérifie les adaptateurs sur un vrai PostgreSQL (Testcontainers) avec le schéma Flyway V1. */
@DataJpaTest(properties = {"spring.cloud.config.enabled=false", "spring.jpa.hibernate.ddl-auto=validate"})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({EtablissementAdapter.class, ClasseAdapter.class, EleveAdapter.class, ImportAdapter.class})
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

    @Autowired EtablissementAdapter etablissements;
    @Autowired ClasseAdapter classes;
    @Autowired EleveAdapter eleves;
    @Autowired ImportAdapter imports;
    @Autowired EntityManager em;

    private Etablissement etablissement;
    private Classe sixiemeA;

    @BeforeEach
    void preparer() {
        etablissement = Etablissement.creer("Lycée de Douala", "UAI-" + UUID.randomUUID().toString().substring(0, 8), "Akwa");
        etablissements.enregistrer(etablissement);
        sixiemeA = Classe.creer(etablissement.getId(), "6e A", "6e", "2026-2027");
        classes.enregistrerTout(List.of(sixiemeA, Classe.creer(etablissement.getId(), "5e B", "5e", "2025-2026")));
    }

    private Eleve eleve(String matricule, String nom) {
        return Eleve.creer(matricule, nom, "Jean", LocalDate.of(2012, 5, 3), "M", sixiemeA.getId());
    }

    @Test
    void enregistreEtRetrouveUnEtablissement() {
        assertThat(etablissements.existe(etablissement.getId())).isTrue();
        assertThat(etablissements.existe(UUID.randomUUID())).isFalse();
        assertThat(etablissements.existeAvecCodeUai(etablissement.getCodeUai())).isTrue();
        assertThat(etablissements.lister()).extracting(Etablissement::getAdresse).contains("Akwa");
    }

    @Test
    void retrouveLesClassesParAnneeScolaire() {
        assertThat(classes.existe(sixiemeA.getId())).isTrue();
        assertThat(classes.deLEtablissement(etablissement.getId())).extracting(Classe::getLibelle)
                .containsExactly("5e B", "6e A");
        assertThat(classes.deLEtablissement(etablissement.getId(), "2026-2027")).extracting(Classe::getId)
                .containsExactly(sixiemeA.getId());
    }

    @Test
    void trouveLesMatriculesDejaEnregistresMemeAuDelaDUnLot() {
        List<Eleve> liste = IntStream.range(0, EleveAdapter.TAILLE_LOT_IN + 5)
                .mapToObj(i -> eleve("MAT" + i, "Nom" + i)).toList();
        eleves.enregistrerTout(liste);

        List<String> cherches = IntStream.range(0, EleveAdapter.TAILLE_LOT_IN + 5)
                .mapToObj(i -> "MAT" + i).collect(java.util.stream.Collectors.toList());
        cherches.add("INCONNU");

        assertThat(eleves.matriculesExistants(cherches)).hasSize(EleveAdapter.TAILLE_LOT_IN + 5)
                .doesNotContain("INCONNU");
        assertThat(eleves.matriculesExistants(Set.of())).isEmpty();
    }

    @Test
    void pagineLesElevesTriesParNom() {
        eleves.enregistrerTout(List.of(eleve("M1", "Ngo"), eleve("M2", "Abena"), eleve("M3", "Fokou")));

        PageEleves page = eleves.deLaClasse(sixiemeA.getId(), 0, 2);

        assertThat(page.total()).isEqualTo(3);
        assertThat(page.contenu()).extracting(Eleve::getNom).containsExactly("Abena", "Fokou");
        assertThat(page.contenu().get(0).getDateNaissance()).isEqualTo(LocalDate.of(2012, 5, 3));
    }

    @Test
    void enregistreEtRelitUnRapportAvecSesErreursDansLOrdre() {
        Instant quand = Instant.now().truncatedTo(ChronoUnit.MICROS);
        var rapport = new RapportImport(UUID.randomUUID(), etablissement.getId(), "eleves.xlsx", 10,
                List.of(new ErreurLigne(7, "sexe", "sexe doit valoir M ou F"),
                        new ErreurLigne(4, "nom", "x".repeat(400))),
                StatutImport.TERMINE_AVEC_ERREURS, quand);

        imports.enregistrer(rapport);
        em.flush();
        em.clear();

        RapportImport relu = imports.trouver(rapport.id()).orElseThrow();
        assertThat(relu.statut()).isEqualTo(StatutImport.TERMINE_AVEC_ERREURS);
        assertThat(relu.creeLe()).isEqualTo(quand);
        assertThat(relu.erreurs()).extracting(ErreurLigne::numLigne).containsExactly(4, 7);
        assertThat(relu.erreurs().get(0).message()).hasSize(300).endsWith("...");
        assertThat(imports.trouver(UUID.randomUUID())).isEmpty();
    }
}
