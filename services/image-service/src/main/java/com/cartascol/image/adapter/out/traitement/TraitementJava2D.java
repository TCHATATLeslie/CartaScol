package com.cartascol.image.adapter.out.traitement;

import com.cartascol.image.application.port.out.TraitementImage;
import com.cartascol.image.domain.exception.PhotoInexploitableException;
import com.cartascol.image.domain.model.Cadre;
import com.cartascol.image.domain.model.FormatPhoto;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Iterator;
import java.util.Locale;

/** Traitement d'image avec Java 2D (inclus dans le JDK, aucune bibliothèque à installer). */
@Component
class TraitementJava2D implements TraitementImage {

    @Override
    public Analyse analyser(byte[] contenu) {
        try (ImageInputStream entree = ImageIO.createImageInputStream(new ByteArrayInputStream(contenu))) {
            Iterator<ImageReader> lecteurs = ImageIO.getImageReaders(entree);
            if (!lecteurs.hasNext()) {
                throw new PhotoInexploitableException("format non reconnu : JPEG ou PNG attendu");
            }
            ImageReader lecteur = lecteurs.next();
            try {
                String format = lecteur.getFormatName().toLowerCase(Locale.ROOT);
                lecteur.setInput(entree);
                int largeur = lecteur.getWidth(0);
                int hauteur = lecteur.getHeight(0);
                return switch (format) {
                    case "jpeg", "jpg" -> new Analyse(largeur, hauteur, "jpg", "image/jpeg");
                    case "png" -> new Analyse(largeur, hauteur, "png", "image/png");
                    default -> throw new PhotoInexploitableException("format " + format + " refusé : JPEG ou PNG attendu");
                };
            } finally {
                lecteur.dispose();
            }
        } catch (IOException e) {
            throw new PhotoInexploitableException("image illisible");
        }
    }

    @Override
    public PhotoNormalisee normaliser(byte[] brute) {
        BufferedImage source = lire(brute);
        Cadre cadre = Cadre.centre(source.getWidth(), source.getHeight());
        BufferedImage sortie = new BufferedImage(FormatPhoto.LARGEUR_SORTIE, FormatPhoto.HAUTEUR_SORTIE,
                BufferedImage.TYPE_INT_RGB);
        Graphics2D g = sortie.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(source,
                    0, 0, FormatPhoto.LARGEUR_SORTIE, FormatPhoto.HAUTEUR_SORTIE,
                    cadre.x(), cadre.y(), cadre.x() + cadre.largeur(), cadre.y() + cadre.hauteur(), null);
        } finally {
            g.dispose();
        }
        return new PhotoNormalisee(enPng(sortie), ScoreQualite.calculer(sortie));
    }

    private static BufferedImage lire(byte[] contenu) {
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(contenu));
            if (image == null) {
                throw new PhotoInexploitableException("image illisible");
            }
            return image;
        } catch (IOException e) {
            throw new PhotoInexploitableException("image illisible");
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
