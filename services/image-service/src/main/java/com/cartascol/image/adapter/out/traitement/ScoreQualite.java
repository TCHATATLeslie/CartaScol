package com.cartascol.image.adapter.out.traitement;

import java.awt.image.BufferedImage;

/**
 * Indicateur simple de qualité entre 0 et 1, pour aider l'opérateur à repérer les photos à revoir :
 * - netteté : écart moyen de luminosité entre pixels voisins (une photo floue a des contours doux) ;
 * - contraste : écart-type de la luminosité ;
 * - exposition : luminosité moyenne proche du milieu (ni trop sombre, ni trop claire).
 */
final class ScoreQualite {

    private ScoreQualite() {
    }

    static double calculer(BufferedImage image) {
        int largeur = image.getWidth();
        int hauteur = image.getHeight();
        double somme = 0;
        double sommeCarres = 0;
        double gradient = 0;
        long nbPixels = 0;
        long nbGradients = 0;
        for (int y = 0; y < hauteur; y += 2) {
            for (int x = 0; x < largeur; x += 2) {
                double l = luminosite(image.getRGB(x, y));
                somme += l;
                sommeCarres += l * l;
                nbPixels++;
                if (x + 1 < largeur && y + 1 < hauteur) {
                    gradient += Math.abs(l - luminosite(image.getRGB(x + 1, y)))
                            + Math.abs(l - luminosite(image.getRGB(x, y + 1)));
                    nbGradients++;
                }
            }
        }
        double moyenne = somme / nbPixels;
        double ecartType = Math.sqrt(Math.max(0, sommeCarres / nbPixels - moyenne * moyenne));
        double nettete = Math.min(1, (nbGradients == 0 ? 0 : gradient / nbGradients) / 12.0);
        double contraste = Math.min(1, ecartType / 64.0);
        double exposition = 1 - Math.abs(moyenne - 128) / 128.0;
        return 0.4 * nettete + 0.3 * contraste + 0.3 * exposition;
    }

    private static double luminosite(int rgb) {
        int r = (rgb >> 16) & 0xff;
        int v = (rgb >> 8) & 0xff;
        int b = rgb & 0xff;
        return 0.299 * r + 0.587 * v + 0.114 * b;
    }
}
