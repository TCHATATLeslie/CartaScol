package com.cartascol.impression.application.port.in;

import com.cartascol.impression.domain.model.OrdreImpression;
import com.cartascol.impression.domain.model.StatutOrdre;

import java.util.UUID;

public interface ChangerStatutUseCase {

    OrdreImpression changer(UUID ordreId, StatutOrdre nouveau, UUID auteur, String commentaire);
}
