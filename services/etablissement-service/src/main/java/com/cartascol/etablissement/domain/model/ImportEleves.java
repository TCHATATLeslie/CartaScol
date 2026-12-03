package com.cartascol.etablissement.domain.model;

import com.cartascol.etablissement.domain.exception.DonneeInvalideException;
import com.cartascol.etablissement.domain.exception.EleveInvalideException;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Règles d'un import d'élèves, en Java pur.
 * Chaque ligne est acceptée ou refusée avec une raison ; une ligne refusée ne bloque pas les autres.
 */
public final class ImportEleves {

    private static final List<DateTimeFormatter> FORMATS_DATE = List.of(
            DateTimeFormatter.ISO_LOCAL_DATE,            // 2012-05-03
            DateTimeFormatter.ofPattern("dd/MM/yyyy"),   // 03/05/2012
            DateTimeFormatter.ofPattern("dd-MM-yyyy"));  // 03-05-2012

    private ImportEleves() {
    }

    /**
     * @param matriculesExistants matricules déjà enregistrés en base
     * @param classesExistantes   classes de l'établissement pour l'année scolaire
     */
    public static AnalyseImport analyser(UUID etablissementId, String anneeScolaire, List<LigneEleve> lignes,
                                         Set<String> matriculesExistants, Collection<Classe> classesExistantes) {
        Map<String, Classe> classes = new HashMap<>();
        classesExistantes.forEach(c -> classes.put(Classe.cle(c.getLibelle()), c));

        List<Eleve> valides = new ArrayList<>();
        List<Classe> nouvelles = new ArrayList<>();
        List<ErreurLigne> erreurs = new ArrayList<>();
        Set<String> vusDansLeFichier = new HashSet<>();

        for (LigneEleve ligne : lignes) {
            try {
                String cle = Classe.cle(ligne.classe());
                Classe classe = classes.get(cle);
                boolean nouvelle = classe == null;
                if (nouvelle) {
                    classe = Classe.creer(etablissementId, ligne.classe(), ligne.niveau(), anneeScolaire);
                }
                Eleve eleve = Eleve.creer(ligne.matricule(), ligne.nom(), ligne.prenom(),
                        parserDate(ligne.dateNaissance()), ligne.sexe(), classe.getId());

                String matricule = eleve.getMatricule();
                if (matriculesExistants.contains(matricule)) {
                    throw new EleveInvalideException("matricule", "matricule déjà enregistré : " + matricule);
                }
                if (!vusDansLeFichier.add(matricule)) {
                    throw new EleveInvalideException("matricule", "matricule en double dans le fichier : " + matricule);
                }
                if (nouvelle) {
                    classes.put(cle, classe);
                    nouvelles.add(classe);
                }
                valides.add(eleve);
            } catch (DonneeInvalideException e) {
                erreurs.add(new ErreurLigne(ligne.numLigne(), e.getChamp(), e.getMessage()));
            }
        }
        return new AnalyseImport(lignes.size(), valides, nouvelles, erreurs);
    }

    /** Accepte 2012-05-03, 03/05/2012 ou 03-05-2012. */
    static LocalDate parserDate(String texte) {
        if (texte == null || texte.isBlank()) {
            throw new EleveInvalideException("dateNaissance", "date de naissance obligatoire");
        }
        for (DateTimeFormatter format : FORMATS_DATE) {
            try {
                return LocalDate.parse(texte.trim(), format);
            } catch (DateTimeParseException ignoree) {
                // on essaie le format suivant
            }
        }
        throw new EleveInvalideException("dateNaissance",
                "date de naissance invalide : " + texte.trim() + " (formats acceptés : 2012-05-03 ou 03/05/2012)");
    }

    /** Découpe une liste en paquets (ex. 500 élèves par message Kafka). */
    public static <T> List<List<T>> decouper(List<T> elements, int taille) {
        if (taille < 1) {
            throw new IllegalArgumentException("taille doit être >= 1");
        }
        List<List<T>> paquets = new ArrayList<>();
        for (int i = 0; i < elements.size(); i += taille) {
            paquets.add(List.copyOf(elements.subList(i, Math.min(i + taille, elements.size()))));
        }
        return paquets;
    }
}
