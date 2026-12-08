package com.cartascol.etablissement.adapter.out.fichier;

import com.cartascol.etablissement.domain.exception.FichierIllisibleException;
import com.cartascol.etablissement.domain.model.LigneEleve;

import java.text.Normalizer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;

/**
 * Repère les colonnes à partir de la ligne d'en-tête, quel que soit leur ordre.
 * « Date de naissance », « date_naissance » et « DateNaissance » désignent la même colonne.
 */
final class ColonnesFichier {

    static final List<String> OBLIGATOIRES = List.of("matricule", "nom", "prenom", "datenaissance", "sexe", "classe");
    static final String NIVEAU = "niveau";

    private final Map<String, Integer> index;

    private ColonnesFichier(Map<String, Integer> index) {
        this.index = index;
    }

    static ColonnesFichier depuisEntete(List<String> entete) {
        Map<String, Integer> index = new HashMap<>();
        for (int i = 0; i < entete.size(); i++) {
            index.putIfAbsent(normaliser(entete.get(i)), i);
        }
        for (String colonne : OBLIGATOIRES) {
            if (!index.containsKey(colonne)) {
                throw new FichierIllisibleException("colonne manquante dans l'en-tête : " + colonne
                        + " (colonnes attendues : matricule, nom, prenom, date_naissance, sexe, classe, niveau)");
            }
        }
        return new ColonnesFichier(index);
    }

    /** Construit une ligne à partir d'une fonction qui donne la valeur de la cellule n° i. */
    LigneEleve ligne(int numLigne, IntFunction<String> cellule) {
        return new LigneEleve(numLigne,
                valeur("matricule", cellule), valeur("nom", cellule), valeur("prenom", cellule),
                valeur("datenaissance", cellule), valeur("sexe", cellule), valeur("classe", cellule),
                valeur(NIVEAU, cellule));
    }

    private String valeur(String colonne, IntFunction<String> cellule) {
        Integer i = index.get(colonne);
        if (i == null) {
            return null;
        }
        String v = cellule.apply(i);
        return v == null ? null : v.trim();
    }

    static String normaliser(String nom) {
        if (nom == null) {
            return "";
        }
        String sansAccent = Normalizer.normalize(nom, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        String n = sansAccent.toLowerCase().replaceAll("[^a-z]", "");
        return n.replace("datede", "date");
    }
}
