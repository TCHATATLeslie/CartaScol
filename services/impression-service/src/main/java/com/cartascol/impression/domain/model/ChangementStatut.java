package com.cartascol.impression.domain.model;

import java.time.Instant;
import java.util.UUID;

/** Une ligne de l'historique : qui a changé le statut, quand, et pourquoi. ancien est null à la création. */
public record ChangementStatut(UUID ordreId, StatutOrdre ancien, StatutOrdre nouveau, UUID auteur, Instant date,
                               String commentaire) {
}
