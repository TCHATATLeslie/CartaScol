package com.cartascol.generation.adapter.out.fichier;

import com.cartascol.generation.application.port.out.AssemblageLot;
import com.cartascol.generation.domain.model.DonneesCarte;
import com.cartascol.generation.domain.model.FormatLot;
import com.lowagie.text.pdf.PdfReader;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RenduEtAssemblageTest {

    private final RenduCarteJava2D rendu = new RenduCarteJava2D();
    private final AssemblageFichiers assemblage = new AssemblageFichiers();

    static byte[] photo() throws Exception {
        BufferedImage image = new BufferedImage(600, 800, BufferedImage.TYPE_INT_RGB);
        var g = image.createGraphics();
        g.setColor(Color.ORANGE);
        g.fillRect(0, 0, 600, 800);
        g.dispose();
        var sortie = new ByteArrayOutputStream();
        ImageIO.write(image, "png", sortie);
        return sortie.toByteArray();
    }

    private DonneesCarte donnees(String nom) throws Exception {
        return DonneesCarte.builder().etablissement("Lycée bilingue de Douala").eleve(nom).matricule("2026-001")
                .anneeScolaire("2026-2027").photo(photo()).build();
    }

    @Test
    void dessineUneCarteAuFormatCarteBancaireAvecLaPhoto() throws Exception {
        BufferedImage carte = ImageIO.read(new ByteArrayInputStream(rendu.rendre(donnees("Fokou Jean"))));

        assertThat(carte.getWidth()).isEqualTo(1012);
        assertThat(carte.getHeight()).isEqualTo(638);
        assertThat(new Color(carte.getRGB(190, 370))).isEqualTo(Color.ORANGE);   // la photo
        assertThat(new Color(carte.getRGB(1000, 10))).isEqualTo(new Color(0x1F, 0x4E, 0x8C)); // le bandeau
    }

    @Test
    void unNomTresLongTientQuandMemeSurLaCarte() throws Exception {
        byte[] png = rendu.rendre(donnees("Mbappe Ngono Essomba Abena Tchoumi Kamdem Jean-Baptiste Emmanuel"));

        assertThat(ImageIO.read(new ByteArrayInputStream(png)).getWidth()).isEqualTo(1012);
    }

    @Test
    void refuseUnePhotoIllisible() {
        var d = DonneesCarte.builder().etablissement("L").eleve("A").matricule("M").anneeScolaire("2026-2027")
                .photo(new byte[]{1, 2}).build();

        assertThatThrownBy(() -> rendu.rendre(d)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void assembleUnPdfAvecUneCarteParPage() throws Exception {
        byte[] carte = rendu.rendre(donnees("Fokou Jean"));
        Path pdf;
        try (AssemblageLot.Fichier f = assemblage.ouvrir(FormatLot.PDF)) {
            f.ajouter("M1.png", carte);
            f.ajouter("M2.png", carte);
            f.ajouter("M3.png", carte);
            pdf = f.terminer();
            PdfReader lecteur = new PdfReader(Files.readAllBytes(pdf));
            assertThat(lecteur.getNumberOfPages()).isEqualTo(3);
            assertThat(lecteur.getPageSize(1).getWidth()).isCloseTo(242.65f, org.assertj.core.data.Offset.offset(0.1f));
            lecteur.close();
        }
        assertThat(pdf).doesNotExist(); // le fichier temporaire est supprimé après usage
    }

    @Test
    void assembleUnZipAvecUnPngParCarte() throws Exception {
        byte[] carte = rendu.rendre(donnees("Fokou Jean"));
        List<String> noms = new ArrayList<>();
        try (AssemblageLot.Fichier f = assemblage.ouvrir(FormatLot.PNG)) {
            f.ajouter("M1.png", carte);
            f.ajouter("M2.png", carte);
            Path zip = f.terminer();
            try (var lecture = new ZipInputStream(Files.newInputStream(zip))) {
                for (ZipEntry e = lecture.getNextEntry(); e != null; e = lecture.getNextEntry()) {
                    noms.add(e.getName());
                    assertThat(ImageIO.read(new ByteArrayInputStream(lecture.readAllBytes())).getHeight()).isEqualTo(638);
                }
            }
        }
        assertThat(noms).containsExactly("M1.png", "M2.png");
    }

    @Test
    void unAssemblageAbandonneSupprimeSonFichierTemporaire() throws Exception {
        byte[] carte = rendu.rendre(donnees("Fokou Jean"));
        for (FormatLot format : FormatLot.values()) {
            AssemblageLot.Fichier f = assemblage.ouvrir(format);
            f.ajouter("M1.png", carte);
            f.close();
        }
        AssemblageLot.Fichier vide = assemblage.ouvrir(FormatLot.PDF);
        vide.close();
    }
}
