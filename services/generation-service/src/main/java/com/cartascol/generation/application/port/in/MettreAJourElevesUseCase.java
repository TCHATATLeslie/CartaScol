package com.cartascol.generation.application.port.in;

import com.cartascol.events.ElevesImportes;
import com.cartascol.events.PhotoValidee;

import java.util.UUID;

/** Tient à jour la liste locale des élèves prêts (eleve_pret) à partir de Kafka. Un eventId n'est traité qu'une fois. */
public interface MettreAJourElevesUseCase {

    void elevesImportes(UUID eventId, ElevesImportes payload);

    void photoValidee(UUID eventId, PhotoValidee payload);
}
