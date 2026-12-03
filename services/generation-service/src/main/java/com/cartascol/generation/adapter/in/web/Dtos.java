package com.cartascol.generation.adapter.in.web;

import com.cartascol.generation.domain.model.FormatLot;
import com.cartascol.generation.domain.model.Lot;
import com.cartascol.generation.domain.model.StatutLot;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

/** Objets échangés en JSON par les routes REST. */
final class Dtos {

    private Dtos() {
    }

    record DemandeLotRequete(@NotNull UUID etablissementId, @NotBlank String nomEtablissement,
                             @NotEmpty Set<UUID> classeIds, @NotBlank String anneeScolaire, @NotNull FormatLot format) {
    }

    record LotReponse(UUID id, UUID etablissementId, Set<UUID> classeIds, FormatLot format, StatutLot statut,
                      int nbCartes, int nbCartesTraitees, int pourcentage, Instant creeLe, Instant termineLe) {
        static LotReponse de(Lot l) {
            return new LotReponse(l.getId(), l.getEtablissementId(), l.getClasseIds(), l.getFormat(), l.getStatut(),
                    l.getNbCartes(), l.getNbTachesFinies(), l.pourcentage(), l.getCreeLe(), l.getTermineLe());
        }
    }
}
