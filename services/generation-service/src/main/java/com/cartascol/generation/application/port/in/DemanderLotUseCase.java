package com.cartascol.generation.application.port.in;

import com.cartascol.generation.domain.model.FormatLot;
import com.cartascol.generation.domain.model.Lot;

import java.util.Set;
import java.util.UUID;

public interface DemanderLotUseCase {

    /** Crée le lot avec les élèves des classes qui ont une photo validée, puis met sa génération en file. */
    Lot demander(UUID etablissementId, String nomEtablissement, Set<UUID> classeIds, String anneeScolaire,
                 FormatLot format, UUID demandePar);
}
