package com.cartascol.events;

import java.util.List;
import java.util.UUID;

/** Payload de eleves.importes (au plus 500 élèves par message). */
public record ElevesImportes(UUID importId, UUID etablissementId, List<EleveImporte> eleves) {

    public record EleveImporte(UUID eleveId, UUID classeId, String matricule, String nom, String prenom) {
    }
}
