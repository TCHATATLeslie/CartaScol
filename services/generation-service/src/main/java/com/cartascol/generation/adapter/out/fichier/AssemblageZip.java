package com.cartascol.generation.adapter.out.fichier;

import com.cartascol.generation.application.port.out.AssemblageLot;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Stratégie PNG : une archive ZIP avec une image PNG par carte, nommée par le matricule. */
class AssemblageZip implements AssemblageLot.Fichier {

    private final Path chemin;
    private final ZipOutputStream zip;
    private boolean termine;

    AssemblageZip(Path chemin) throws IOException {
        this.chemin = chemin;
        this.zip = new ZipOutputStream(Files.newOutputStream(chemin));
    }

    @Override
    public void ajouter(String nom, byte[] png) {
        try {
            zip.putNextEntry(new ZipEntry(nom));
            zip.write(png);
            zip.closeEntry();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public Path terminer() {
        try {
            zip.close();
            termine = true;
            return chemin;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void close() {
        try {
            if (!termine) {
                zip.close();
            }
            Files.deleteIfExists(chemin);
        } catch (IOException e) {
            // Le fichier temporaire sera supprimé par le système : rien de bloquant
        }
    }
}
