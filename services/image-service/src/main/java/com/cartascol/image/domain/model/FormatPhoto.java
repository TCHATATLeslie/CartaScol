package com.cartascol.image.domain.model;

/** Règles de format des photos d'identité CartaScol. */
public final class FormatPhoto {

    /** Taille maximale du fichier envoyé par l'appli : 8 Mo. */
    public static final long TAILLE_MAX_OCTETS = 8L * 1024 * 1024;

    /** En dessous, la photo serait floue une fois imprimée sur la carte. */
    public static final int LARGEUR_MIN = 300;
    public static final int HAUTEUR_MIN = 400;

    /** Photo normalisée : portrait 3:4, toujours la même taille, en PNG. */
    public static final int LARGEUR_SORTIE = 600;
    public static final int HAUTEUR_SORTIE = 800;

    private FormatPhoto() {
    }

    public static boolean assezGrande(int largeur, int hauteur) {
        return largeur >= LARGEUR_MIN && hauteur >= HAUTEUR_MIN;
    }
}
