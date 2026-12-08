package com.cartascol.image.domain.model;

/**
 * Zone à garder dans la photo brute : le plus grand rectangle au format 3:4, centré.
 * Recadrage simple (sans détection de visage) : le photographe centre l'élève à la prise de vue.
 */
public record Cadre(int x, int y, int largeur, int hauteur) {

    public static Cadre centre(int largeurImage, int hauteurImage) {
        if (largeurImage <= 0 || hauteurImage <= 0) {
            throw new IllegalArgumentException("dimensions invalides : " + largeurImage + "x" + hauteurImage);
        }
        int largeur = largeurImage;
        int hauteur = largeur * FormatPhoto.HAUTEUR_SORTIE / FormatPhoto.LARGEUR_SORTIE;
        if (hauteur > hauteurImage) {
            // Photo trop « large » : on garde toute la hauteur et on coupe à gauche et à droite
            hauteur = hauteurImage;
            largeur = hauteur * FormatPhoto.LARGEUR_SORTIE / FormatPhoto.HAUTEUR_SORTIE;
        }
        return new Cadre((largeurImage - largeur) / 2, (hauteurImage - hauteur) / 2, largeur, hauteur);
    }
}
