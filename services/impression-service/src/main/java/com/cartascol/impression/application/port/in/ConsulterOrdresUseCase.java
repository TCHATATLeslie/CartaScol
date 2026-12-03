package com.cartascol.impression.application.port.in;

import com.cartascol.impression.domain.model.ChangementStatut;
import com.cartascol.impression.domain.model.OrdreImpression;
import com.cartascol.impression.domain.model.StatutOrdre;

import java.util.List;
import java.util.UUID;

public interface ConsulterOrdresUseCase {

    /** File de travail de l'imprimeur. statut et etablissementId peuvent être null (pas de filtre). */
    List<OrdreImpression> lister(StatutOrdre statut, UUID etablissementId);

    OrdreAvecHistorique trouver(UUID ordreId);

    record OrdreAvecHistorique(OrdreImpression ordre, List<ChangementStatut> historique) {
    }
}
