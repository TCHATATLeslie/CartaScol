package com.cartascol.generation.adapter.out.fichier;

import com.cartascol.generation.application.port.out.AssemblageLot;
import com.lowagie.text.Document;
import com.lowagie.text.Image;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfWriter;

import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Stratégie PDF : une carte par page, page au format carte bancaire (85,6 x 54 mm), avec OpenPDF. */
class AssemblagePdf implements AssemblageLot.Fichier {

    /** 85,6 x 54 mm en points PDF (1 point = 1/72 de pouce). */
    static final Rectangle FORMAT_CARTE = new Rectangle(242.65f, 153.07f);

    private final Path chemin;
    private final OutputStream sortie;
    private final Document document;
    private int nbPages;

    AssemblagePdf(Path chemin) throws IOException {
        this.chemin = chemin;
        this.sortie = Files.newOutputStream(chemin);
        this.document = new Document(FORMAT_CARTE, 0, 0, 0, 0);
        PdfWriter.getInstance(document, sortie);
        document.open();
    }

    @Override
    public void ajouter(String nom, byte[] png) {
        try {
            if (nbPages > 0) {
                document.newPage();
            }
            Image image = Image.getInstance(png);
            image.scaleAbsolute(FORMAT_CARTE.getWidth(), FORMAT_CARTE.getHeight());
            image.setAbsolutePosition(0, 0);
            document.add(image);
            nbPages++;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public Path terminer() {
        document.close();
        return chemin;
    }

    @Override
    public void close() {
        try {
            if (document.isOpen() && nbPages > 0) {
                document.close();
            }
            sortie.close();
            Files.deleteIfExists(chemin);
        } catch (IOException | RuntimeException e) {
            // Le fichier temporaire sera supprimé par le système : rien de bloquant
        }
    }
}
