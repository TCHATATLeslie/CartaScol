package com.cartascol.image.adapter.out.traitement;

import com.cartascol.image.application.port.out.TraitementImage;
import com.cartascol.image.domain.exception.PhotoInexploitableException;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TraitementJava2DTest {

    private final TraitementJava2D traitement = new TraitementJava2D();

    /** Image de test : fond gris, avec un carré rouge au centre et du bruit pour simuler des détails. */
    static byte[] photo(int largeur, int hauteur, String format) throws Exception {
        BufferedImage image = new BufferedImage(largeur, hauteur, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(Color.GRAY);
        g.fillRect(0, 0, largeur, hauteur);
        g.setColor(Color.RED);
        g.fillRect(largeur / 2 - 20, hauteur / 2 - 20, 40, 40);
        g.dispose();
        Random hasard = new Random(42);
        for (int i = 0; i < largeur * hauteur / 4; i++) {
            int gris = hasard.nextInt(256);
            image.setRGB(hasard.nextInt(largeur), hasard.nextInt(hauteur), new Color(gris, gris, gris).getRGB());
        }
        var sortie = new ByteArrayOutputStream();
        ImageIO.write(image, format, sortie);
        return sortie.toByteArray();
    }

    private static byte[] uni(Color couleur) throws Exception {
        BufferedImage image = new BufferedImage(600, 800, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(couleur);
        g.fillRect(0, 0, 600, 800);
        g.dispose();
        var sortie = new ByteArrayOutputStream();
        ImageIO.write(image, "png", sortie);
        return sortie.toByteArray();
    }

    @Test
    void reconnaitUnJpegEtSesDimensions() throws Exception {
        assertThat(traitement.analyser(photo(1200, 900, "jpg")))
                .isEqualTo(new TraitementImage.Analyse(1200, 900, "jpg", "image/jpeg"));
    }

    @Test
    void reconnaitUnPng() throws Exception {
        assertThat(traitement.analyser(photo(300, 400, "png")))
                .isEqualTo(new TraitementImage.Analyse(300, 400, "png", "image/png"));
    }

    @Test
    void refuseUnFichierQuiNEstPasUneImage() {
        assertThatThrownBy(() -> traitement.analyser("bonjour".getBytes()))
                .isInstanceOf(PhotoInexploitableException.class);
        assertThatThrownBy(() -> traitement.normaliser("bonjour".getBytes()))
                .isInstanceOf(PhotoInexploitableException.class);
    }

    @Test
    void refuseUnFormatAutreQueJpegOuPng() throws Exception {
        assertThatThrownBy(() -> traitement.analyser(photo(400, 400, "bmp")))
                .isInstanceOf(PhotoInexploitableException.class)
                .hasMessageContaining("bmp");
    }

    @Test
    void produitUnPng600x800QuelQueSoitLeFormatDEntree() throws Exception {
        for (byte[] entree : new byte[][]{photo(4000, 3000, "jpg"), photo(1080, 1920, "png")}) {
            TraitementImage.PhotoNormalisee resultat = traitement.normaliser(entree);

            BufferedImage sortie = ImageIO.read(new ByteArrayInputStream(resultat.png()));
            assertThat(sortie.getWidth()).isEqualTo(600);
            assertThat(sortie.getHeight()).isEqualTo(800);
            assertThat(traitement.analyser(resultat.png()).extension()).isEqualTo("png");
            assertThat(resultat.scoreQualite()).isBetween(0.0, 1.0);
        }
    }

    @Test
    void leRecadrageGardeLeCentreDeLaPhoto() throws Exception {
        // Photo paysage : bandes bleues sur les côtés (coupées), élève en rouge au centre (gardé)
        BufferedImage paysage = new BufferedImage(4000, 3000, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = paysage.createGraphics();
        g.setColor(Color.BLUE);
        g.fillRect(0, 0, 4000, 3000);
        g.setColor(Color.RED);
        g.fillRect(1500, 1000, 1000, 1000);
        g.dispose();
        var png = new ByteArrayOutputStream();
        ImageIO.write(paysage, "png", png);

        BufferedImage sortie = ImageIO.read(new ByteArrayInputStream(traitement.normaliser(png.toByteArray()).png()));

        assertThat(new Color(sortie.getRGB(300, 400))).isEqualTo(Color.RED);
        // Le bord gauche du cadre (x=875 dans l'original) est encore bleu : les bandes 0..875 ont été coupées
        assertThat(new Color(sortie.getRGB(5, 400))).isEqualTo(Color.BLUE);
    }

    @Test
    void unePhotoDetailleeAUnMeilleurScoreQuUneImageUnie() throws Exception {
        double detaillee = traitement.normaliser(photo(600, 800, "png")).scoreQualite();
        double grise = traitement.normaliser(uni(Color.GRAY)).scoreQualite();
        double noire = traitement.normaliser(uni(Color.BLACK)).scoreQualite();

        assertThat(detaillee).isGreaterThan(grise);
        assertThat(grise).isGreaterThan(noire);
        assertThat(noire).isLessThan(0.1);
    }
}
