package com.cartascol.image.application.port.out;

/** Lecture et transformation des pixels. Lève PhotoInexploitableException si le fichier n'est pas une photo. */
public interface TraitementImage {

    /** Format et dimensions, sans décoder toute l'image. */
    Analyse analyser(byte[] contenu);

    /** Recadrage centré 3:4, redimensionnement 600x800, PNG, et score de qualité entre 0 et 1. */
    PhotoNormalisee normaliser(byte[] brute);

    record Analyse(int largeur, int hauteur, String extension, String typeMime) {
    }

    record PhotoNormalisee(byte[] png, double scoreQualite) {
    }
}
