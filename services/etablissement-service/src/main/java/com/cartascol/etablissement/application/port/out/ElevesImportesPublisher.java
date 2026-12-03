package com.cartascol.etablissement.application.port.out;

import com.cartascol.events.ElevesImportes;

/** Prévient les autres services (shooting, generation, notification) que des élèves ont été importés. */
public interface ElevesImportesPublisher {

    void publier(ElevesImportes payload);
}
