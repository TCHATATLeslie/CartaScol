package com.cartascol.generation.domain.model;

import java.util.UUID;

/**
 * Élève prêt pour sa carte : connu par eleves.importes, avec une photo validée (photo.validee).
 * Copie locale des données des autres services, mise à jour par Kafka.
 */
public record EleveAvecPhoto(UUID eleveId, UUID etablissementId, UUID classeId, String matricule, String nom,
                             String prenom, UUID imageId) {

    public String nomComplet() {
        return nom + " " + prenom;
    }
}
