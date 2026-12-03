package com.cartascol.generation.application.port.in;

import com.cartascol.generation.domain.model.Lot;

import java.io.InputStream;
import java.util.List;
import java.util.UUID;

public interface ConsulterLotsUseCase {

    Lot trouver(UUID lotId);

    List<Lot> deLEtablissement(UUID etablissementId);

    /** Le fichier du lot (PDF ou ZIP). Erreur 404 tant que le lot n'est pas généré. */
    InputStream fichier(UUID lotId);
}
