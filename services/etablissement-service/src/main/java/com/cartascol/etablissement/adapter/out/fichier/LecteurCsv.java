package com.cartascol.etablissement.adapter.out.fichier;

import com.cartascol.etablissement.application.port.out.LecteurFichierEleves;
import com.cartascol.etablissement.domain.exception.FichierIllisibleException;
import com.cartascol.etablissement.domain.model.LigneEleve;
import com.opencsv.CSVParserBuilder;
import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import com.opencsv.exceptions.CsvException;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Lit un fichier CSV séparé par « ; » (Excel en français) ou par « , ». */
@Component
public class LecteurCsv implements LecteurFichierEleves {

    @Override
    public boolean accepte(String nomFichier) {
        return nomFichier.toLowerCase().endsWith(".csv");
    }

    @Override
    public List<LigneEleve> lire(InputStream contenu) {
        String texte = lireTexte(contenu);
        char separateur = separateur(texte);
        try (CSVReader reader = new CSVReaderBuilder(new StringReader(texte))
                .withCSVParser(new CSVParserBuilder().withSeparator(separateur).build())
                .build()) {
            List<String[]> lignes = reader.readAll();
            if (lignes.isEmpty()) {
                throw new FichierIllisibleException("fichier vide");
            }
            ColonnesFichier colonnes = ColonnesFichier.depuisEntete(Arrays.asList(lignes.get(0)));
            List<LigneEleve> resultat = new ArrayList<>();
            for (int i = 1; i < lignes.size(); i++) {
                String[] cellules = lignes.get(i);
                if (estVide(cellules)) {
                    continue;
                }
                resultat.add(colonnes.ligne(i + 1, c -> c < cellules.length ? cellules[c] : null));
            }
            return resultat;
        } catch (IOException | CsvException e) {
            throw new FichierIllisibleException("fichier CSV illisible : " + e.getMessage(), e);
        }
    }

    private static String lireTexte(InputStream contenu) {
        try {
            String texte = new String(contenu.readAllBytes(), StandardCharsets.UTF_8);
            return texte.startsWith("﻿") ? texte.substring(1) : texte; // BOM ajouté par Excel
        } catch (IOException e) {
            throw new FichierIllisibleException("fichier illisible", e);
        }
    }

    private static char separateur(String texte) {
        int fin = texte.indexOf('\n');
        String entete = fin < 0 ? texte : texte.substring(0, fin);
        long pointsVirgules = entete.chars().filter(c -> c == ';').count();
        long virgules = entete.chars().filter(c -> c == ',').count();
        return pointsVirgules >= virgules ? ';' : ',';
    }

    private static boolean estVide(String[] cellules) {
        return Arrays.stream(cellules).allMatch(c -> c == null || c.isBlank());
    }
}
