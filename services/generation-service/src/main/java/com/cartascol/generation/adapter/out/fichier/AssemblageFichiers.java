package com.cartascol.generation.adapter.out.fichier;

import com.cartascol.generation.application.port.out.AssemblageLot;
import com.cartascol.generation.domain.model.FormatLot;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Choisit la stratégie d'assemblage selon le format demandé (patron Strategy). */
@Component
class AssemblageFichiers implements AssemblageLot {

    @Override
    public Fichier ouvrir(FormatLot format) {
        try {
            Path temporaire = Files.createTempFile("lot-", "." + format.extension());
            return switch (format) {
                case PDF -> new AssemblagePdf(temporaire);
                case PNG -> new AssemblageZip(temporaire);
            };
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
