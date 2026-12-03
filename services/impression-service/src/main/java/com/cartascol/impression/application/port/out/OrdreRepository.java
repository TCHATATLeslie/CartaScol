package com.cartascol.impression.application.port.out;

import com.cartascol.impression.domain.model.ChangementStatut;
import com.cartascol.impression.domain.model.OrdreImpression;
import com.cartascol.impression.domain.model.StatutOrdre;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrdreRepository {

    /** Crée l'ordre et sa première ligne d'historique. */
    void creer(OrdreImpression ordre, ChangementStatut creation);

    /** Met à jour l'ordre (contrôle de version : 409 si quelqu'un l'a modifié entre-temps) et ajoute l'historique. */
    void enregistrer(OrdreImpression ordre, ChangementStatut changement);

    Optional<OrdreImpression> trouver(UUID id);

    boolean existePourLot(UUID lotId);

    List<OrdreImpression> lister(StatutOrdre statut, UUID etablissementId);

    /** Historique de l'ordre, du plus ancien au plus récent. */
    List<ChangementStatut> historique(UUID ordreId);
}
