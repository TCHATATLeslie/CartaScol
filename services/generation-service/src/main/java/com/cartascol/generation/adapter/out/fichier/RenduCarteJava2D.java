package com.cartascol.generation.adapter.out.fichier;

import com.cartascol.generation.application.port.out.RenduCarte;
import com.cartascol.generation.domain.model.DonneesCarte;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

/**
 * Modèle de carte « standard », dessiné avec Java 2D.
 * Format carte bancaire (85,6 x 54 mm) à 300 points par pouce : 1012 x 638 pixels.
 */
@Component
class RenduCarteJava2D implements RenduCarte {

    static final int LARGEUR = 1012;
    static final int HAUTEUR = 638;
    private static final Color BLEU = new Color(0x1F, 0x4E, 0x8C);
    private static final Color GRIS = new Color(0x55, 0x5B, 0x66);

    @Override
    public byte[] rendre(DonneesCarte d) {
        BufferedImage carte = new BufferedImage(LARGEUR, HAUTEUR, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = carte.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);

            // Fond et bandeau de l'établissement
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, LARGEUR, HAUTEUR);
            g.setColor(BLEU);
            g.fillRect(0, 0, LARGEUR, 130);
            g.setColor(Color.WHITE);
            ecrire(g, d.nomEtablissement().toUpperCase(), new Font(Font.SANS_SERIF, Font.BOLD, 44), 40, 80, LARGEUR - 80);
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 28));
            g.drawString("CARTE SCOLAIRE " + d.anneeScolaire(), 40, 118);

            // Photo d'identité 3:4 à gauche
            g.drawImage(lirePhoto(d.photo()), 40, 170, 300, 400, null);
            g.setColor(BLEU);
            g.setStroke(new BasicStroke(4));
            g.drawRect(40, 170, 300, 400);

            // Identité de l'élève
            g.setColor(GRIS);
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 26));
            g.drawString("Nom et prénom", 380, 220);
            g.drawString("Matricule", 380, 360);
            g.drawString("Année scolaire", 380, 480);
            g.setColor(Color.BLACK);
            ecrire(g, d.nomComplet(), new Font(Font.SANS_SERIF, Font.BOLD, 44), 380, 275, LARGEUR - 420);
            g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 44));
            g.drawString(d.matricule(), 380, 415);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 40));
            g.drawString(d.anneeScolaire(), 380, 530);
        } finally {
            g.dispose();
        }
        return enPng(carte);
    }

    /** Écrit le texte en réduisant la police s'il est trop long pour la place disponible. */
    private static void ecrire(Graphics2D g, String texte, Font police, int x, int y, int largeurMax) {
        Font f = police;
        FontMetrics m = g.getFontMetrics(f);
        while (m.stringWidth(texte) > largeurMax && f.getSize() > 18) {
            f = f.deriveFont((float) f.getSize() - 2);
            m = g.getFontMetrics(f);
        }
        g.setFont(f);
        g.drawString(texte, x, y);
    }

    private static BufferedImage lirePhoto(byte[] photo) {
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(photo));
            if (image == null) {
                throw new IllegalArgumentException("photo illisible");
            }
            return image;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static byte[] enPng(BufferedImage image) {
        try {
            var sortie = new ByteArrayOutputStream();
            ImageIO.write(image, "png", sortie);
            return sortie.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
