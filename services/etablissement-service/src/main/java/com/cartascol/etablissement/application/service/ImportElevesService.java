package com.cartascol.etablissement.application.service;

import com.cartascol.etablissement.application.port.in.ImporterElevesUseCase;
import com.cartascol.etablissement.application.port.out.ClasseRepository;
import com.cartascol.etablissement.application.port.out.EleveRepository;
import com.cartascol.etablissement.application.port.out.ElevesImportesPublisher;
import com.cartascol.etablissement.application.port.out.EtablissementRepository;
import com.cartascol.etablissement.application.port.out.ImportRepository;
import com.cartascol.etablissement.application.port.out.LecteurFichierEleves;
import com.cartascol.etablissement.domain.exception.FichierIllisibleException;
import com.cartascol.etablissement.domain.exception.RessourceIntrouvableException;
import com.cartascol.etablissement.domain.model.AnalyseImport;
import com.cartascol.etablissement.domain.model.Classe;
import com.cartascol.etablissement.domain.model.Eleve;
import com.cartascol.etablissement.domain.model.ImportEleves;
import com.cartascol.etablissement.domain.model.LigneEleve;
import com.cartascol.etablissement.domain.model.RapportImport;
import com.cartascol.events.ElevesImportes;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Import d'un fichier d'élèves : lire, valider, enregistrer, publier eleves.importes.
 */
@Service
public class ImportElevesService implements ImporterElevesUseCase {

    /** Taille maximale d'un message eleves.importes (voir le document d'architecture). */
    static final int ELEVES_PAR_MESSAGE = 500;

    private final List<LecteurFichierEleves> lecteurs;
    private final EtablissementRepository etablissements;
    private final ClasseRepository classes;
    private final EleveRepository eleves;
    private final ImportRepository imports;
    private final ElevesImportesPublisher publisher;
    private final Clock horloge;

    public ImportElevesService(List<LecteurFichierEleves> lecteurs, EtablissementRepository etablissements,
                               ClasseRepository classes, EleveRepository eleves, ImportRepository imports,
                               ElevesImportesPublisher publisher, Clock horloge) {
        this.lecteurs = lecteurs;
        this.etablissements = etablissements;
        this.classes = classes;
        this.eleves = eleves;
        this.imports = imports;
        this.publisher = publisher;
        this.horloge = horloge;
    }

    @Override
    @Transactional
    public RapportImport importer(UUID etablissementId, String nomFichier, InputStream contenu) {
        if (!etablissements.existe(etablissementId)) {
            throw new RessourceIntrouvableException("établissement introuvable : " + etablissementId);
        }
        List<LigneEleve> lignes = lecteurPour(nomFichier).lire(contenu);

        String annee = Classe.anneeScolaireDe(LocalDate.now(horloge));
        Set<String> matricules = lignes.stream()
                .map(LigneEleve::matricule)
                .filter(Objects::nonNull)
                .map(String::trim)
                .collect(Collectors.toSet());

        AnalyseImport analyse = ImportEleves.analyser(etablissementId, annee, lignes,
                eleves.matriculesExistants(matricules), classes.deLEtablissement(etablissementId, annee));

        classes.enregistrerTout(analyse.nouvellesClasses());
        eleves.enregistrerTout(analyse.elevesValides());
        RapportImport rapport = RapportImport.depuis(UUID.randomUUID(), etablissementId, nomFichier, analyse,
                horloge.instant());
        imports.enregistrer(rapport);

        for (List<Eleve> paquet : ImportEleves.decouper(analyse.elevesValides(), ELEVES_PAR_MESSAGE)) {
            publisher.publier(new ElevesImportes(rapport.id(), etablissementId, paquet.stream()
                    .map(e -> new ElevesImportes.EleveImporte(e.getId(), e.getClasseId(), e.getMatricule(),
                            e.getNom(), e.getPrenom()))
                    .toList()));
        }
        return rapport;
    }

    @Override
    @Transactional(readOnly = true)
    public RapportImport rapport(UUID importId) {
        return imports.trouver(importId)
                .orElseThrow(() -> new RessourceIntrouvableException("import introuvable : " + importId));
    }

    private LecteurFichierEleves lecteurPour(String nomFichier) {
        String nom = nomFichier == null ? "" : nomFichier;
        return lecteurs.stream()
                .filter(l -> l.accepte(nom))
                .findFirst()
                .orElseThrow(() -> new FichierIllisibleException(
                        "format non pris en charge : envoyez un fichier .csv ou .xlsx"));
    }
}
