package com.cartascol.generation.application.port.out;

import com.cartascol.generation.domain.model.Carte;
import com.cartascol.generation.domain.model.Lot;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LotRepository {

    /** Crée le lot et ses cartes, dans une seule transaction. */
    void creer(Lot lot, List<Carte> cartes);

    /** Met à jour l'état du lot (progression, statut). */
    void enregistrer(Lot lot);

    /** Met à jour le statut d'une carte et la progression du lot, dans une seule transaction. */
    void enregistrerAvancement(Lot lot, Carte carte);

    Optional<Lot> trouver(UUID id);

    List<Lot> deLEtablissement(UUID etablissementId);

    /** Les cartes du lot, triées par nom d'élève (l'ordre d'impression). */
    List<Carte> cartes(UUID lotId);
}
