package com.cartascol.etablissement.application.port.in;

import com.cartascol.etablissement.domain.model.RapportImport;

import java.io.InputStream;
import java.util.UUID;

public interface ImporterElevesUseCase {

    /** Lit le fichier (.csv ou .xlsx), enregistre les élèves valides et renvoie le rapport. */
    RapportImport importer(UUID etablissementId, String nomFichier, InputStream contenu);

    RapportImport rapport(UUID importId);
}
