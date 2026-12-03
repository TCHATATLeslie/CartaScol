package com.cartascol.etablissement.application.service;

import com.cartascol.etablissement.application.port.out.ClasseRepository;
import com.cartascol.etablissement.application.port.out.EleveRepository;
import com.cartascol.etablissement.application.port.out.ElevesImportesPublisher;
import com.cartascol.etablissement.application.port.out.EtablissementRepository;
import com.cartascol.etablissement.application.port.out.ImportRepository;
import com.cartascol.etablissement.application.port.out.LecteurFichierEleves;
import com.cartascol.etablissement.domain.exception.FichierIllisibleException;
import com.cartascol.etablissement.domain.exception.RessourceIntrouvableException;
import com.cartascol.etablissement.domain.model.Classe;
import com.cartascol.etablissement.domain.model.Eleve;
import com.cartascol.etablissement.domain.model.LigneEleve;
import com.cartascol.etablissement.domain.model.RapportImport;
import com.cartascol.etablissement.domain.model.StatutImport;
import com.cartascol.events.ElevesImportes;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ImportElevesServiceTest {

    private static final Instant MAINTENANT = Instant.parse("2026-12-02T08:00:00Z");

    @Mock LecteurFichierEleves lecteurCsv;
    @Mock EtablissementRepository etablissements;
    @Mock ClasseRepository classes;
    @Mock EleveRepository eleves;
    @Mock ImportRepository imports;
    @Mock ElevesImportesPublisher publisher;

    private final UUID etablissementId = UUID.randomUUID();
    private final InputStream fichier = new ByteArrayInputStream(new byte[0]);
    private ImportElevesService service;

    @BeforeEach
    void preparer() {
        service = new ImportElevesService(List.of(lecteurCsv), etablissements, classes, eleves, imports, publisher,
                Clock.fixed(MAINTENANT, ZoneOffset.UTC));
        lenient().when(lecteurCsv.accepte("eleves.csv")).thenReturn(true);
        lenient().when(etablissements.existe(etablissementId)).thenReturn(true);
    }

    private static LigneEleve ligne(int num, String matricule) {
        return new LigneEleve(num, matricule, "Fokou", "Jean", "2012-05-03", "M", "6e A", "6e");
    }

    @Test
    void enregistreLesElevesValidesEtRenvoieLeRapport() {
        when(lecteurCsv.lire(fichier)).thenReturn(List.of(ligne(2, "M1"), ligne(3, ""), ligne(4, "M3")));
        when(eleves.matriculesExistants(anyCollection())).thenReturn(Set.of());
        when(classes.deLEtablissement(etablissementId, "2026-2027")).thenReturn(List.of());

        RapportImport rapport = service.importer(etablissementId, "eleves.csv", fichier);

        assertThat(rapport.statut()).isEqualTo(StatutImport.TERMINE_AVEC_ERREURS);
        assertThat(rapport.nbLignes()).isEqualTo(3);
        assertThat(rapport.nbImportes()).isEqualTo(2);
        assertThat(rapport.creeLe()).isEqualTo(MAINTENANT);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Eleve>> enregistres = ArgumentCaptor.forClass(List.class);
        verify(eleves).enregistrerTout(enregistres.capture());
        assertThat(enregistres.getValue()).extracting(Eleve::getMatricule).containsExactly("M1", "M3");

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Classe>> nouvellesClasses = ArgumentCaptor.forClass(List.class);
        verify(classes).enregistrerTout(nouvellesClasses.capture());
        assertThat(nouvellesClasses.getValue()).extracting(Classe::getAnneeScolaire).containsExactly("2026-2027");

        verify(imports).enregistrer(rapport);
    }

    @Test
    void publieElevesImportesAvecLesIdentifiantsDesEleves() {
        when(lecteurCsv.lire(fichier)).thenReturn(List.of(ligne(2, "M1")));
        when(eleves.matriculesExistants(anyCollection())).thenReturn(Set.of());

        RapportImport rapport = service.importer(etablissementId, "eleves.csv", fichier);

        ArgumentCaptor<ElevesImportes> message = ArgumentCaptor.forClass(ElevesImportes.class);
        verify(publisher).publier(message.capture());
        assertThat(message.getValue().importId()).isEqualTo(rapport.id());
        assertThat(message.getValue().etablissementId()).isEqualTo(etablissementId);
        assertThat(message.getValue().eleves()).singleElement()
                .satisfies(e -> assertThat(e.matricule()).isEqualTo("M1"));
    }

    @Test
    void decoupeLaPublicationEnMessagesDe500Eleves() {
        List<LigneEleve> lignes = new ArrayList<>();
        IntStream.rangeClosed(1, 1200).forEach(i -> lignes.add(ligne(i + 1, "M" + i)));
        when(lecteurCsv.lire(fichier)).thenReturn(lignes);
        when(eleves.matriculesExistants(anyCollection())).thenReturn(Set.of());

        service.importer(etablissementId, "eleves.csv", fichier);

        ArgumentCaptor<ElevesImportes> messages = ArgumentCaptor.forClass(ElevesImportes.class);
        verify(publisher, times(3)).publier(messages.capture());
        assertThat(messages.getAllValues()).extracting(m -> m.eleves().size()).containsExactly(500, 500, 200);
    }

    @Test
    void neRienPublierSiAucunEleveNEstValide() {
        when(lecteurCsv.lire(fichier)).thenReturn(List.of(ligne(2, "M1")));
        when(eleves.matriculesExistants(anyCollection())).thenReturn(Set.of("M1"));

        RapportImport rapport = service.importer(etablissementId, "eleves.csv", fichier);

        assertThat(rapport.statut()).isEqualTo(StatutImport.ECHEC);
        verify(publisher, never()).publier(any());
    }

    @Test
    void refuseUnFormatDeFichierInconnu() {
        assertThatThrownBy(() -> service.importer(etablissementId, "eleves.pdf", fichier))
                .isInstanceOf(FichierIllisibleException.class)
                .hasMessageContaining(".csv");
    }

    @Test
    void refuseUnFichierSansNom() {
        assertThatThrownBy(() -> service.importer(etablissementId, null, fichier))
                .isInstanceOf(FichierIllisibleException.class);
    }

    @Test
    void erreur404SiLEtablissementNExistePas() {
        UUID inconnu = UUID.randomUUID();

        assertThatThrownBy(() -> service.importer(inconnu, "eleves.csv", fichier))
                .isInstanceOf(RessourceIntrouvableException.class);
        verify(eleves, never()).enregistrerTout(any());
    }

    @Test
    void renvoieUnRapportEnregistre() {
        UUID id = UUID.randomUUID();
        var rapport = new RapportImport(id, etablissementId, "f.csv", 1, List.of(), StatutImport.TERMINE, MAINTENANT);
        when(imports.trouver(id)).thenReturn(Optional.of(rapport));

        assertThat(service.rapport(id)).isSameAs(rapport);
    }

    @Test
    void erreur404SiLeRapportNExistePas() {
        when(imports.trouver(any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.rapport(UUID.randomUUID()))
                .isInstanceOf(RessourceIntrouvableException.class);
    }

    @Test
    void neChercheQueLesMatriculesDuFichier() {
        when(lecteurCsv.lire(fichier)).thenReturn(List.of(ligne(2, " M1 "), ligne(3, null)));
        when(eleves.matriculesExistants(anyCollection())).thenReturn(Set.of());

        service.importer(etablissementId, "eleves.csv", fichier);

        verify(eleves).matriculesExistants(eq(Set.of("M1")));
    }
}
