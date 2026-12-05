package com.cartascol.template.domain.model;

import com.cartascol.template.domain.exception.DonneeInvalideException;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Mise en forme d'une carte : couleurs, orientation, champs imprimés, QR code du matricule et logo.
 * Valeur immuable, validée à la construction.
 */
public record Apparence(String couleurFond, String couleurTexte, Orientation orientation, Set<ChampCarte> champs,
                        boolean qrCodeMatricule, String cleLogo) {

    private static final Pattern COULEUR = Pattern.compile("^#[0-9A-Fa-f]{6}$");

    public Apparence {
        couleurFond = couleur("couleurFond", couleurFond);
        couleurTexte = couleur("couleurTexte", couleurTexte);
        if (couleurFond.equals(couleurTexte)) {
            throw new DonneeInvalideException("couleurTexte", "le texte doit se distinguer de la couleur de fond");
        }
        if (orientation == null) {
            throw new DonneeInvalideException("orientation", "orientation obligatoire");
        }
        if (champs == null || champs.isEmpty()) {
            throw new DonneeInvalideException("champs", "choisir au moins un champ à imprimer");
        }
        champs = Collections.unmodifiableSet(EnumSet.copyOf(champs));
        cleLogo = cleLogo == null || cleLogo.isBlank() ? null : cleLogo.strip();
    }

    /** Apparence proposée à la création d'un modèle. */
    public static Apparence parDefaut() {
        return new Apparence("#FFFFFF", "#1A1A1A", Orientation.PAYSAGE,
                EnumSet.of(ChampCarte.NOM_ETABLISSEMENT, ChampCarte.NOM_COMPLET, ChampCarte.MATRICULE,
                        ChampCarte.CLASSE, ChampCarte.ANNEE_SCOLAIRE),
                true, null);
    }

    private static String couleur(String champ, String valeur) {
        if (valeur == null || !COULEUR.matcher(valeur.strip()).matches()) {
            throw new DonneeInvalideException(champ, "couleur au format #RRGGBB attendue");
        }
        return valeur.strip().toUpperCase();
    }
}
