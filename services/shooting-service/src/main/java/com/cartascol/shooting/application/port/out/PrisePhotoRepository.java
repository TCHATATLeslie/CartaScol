package com.cartascol.shooting.application.port.out;

import com.cartascol.shooting.domain.model.PrisePhoto;
import com.cartascol.shooting.domain.model.StatutPhoto;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface PrisePhotoRepository {

    /** Crée la prise ou met à jour la prise existante (contrôle de version). */
    void enregistrer(PrisePhoto prise);

    void enregistrerNouvelles(List<PrisePhoto> prises);

    Optional<PrisePhoto> trouver(UUID id);

    Optional<PrisePhoto> parEleve(UUID eleveId);

    /** Parmi les élèves donnés, ceux qui ont déjà une prise. */
    Set<UUID> elevesDejaConnus(Collection<UUID> eleveIds);

    List<PrisePhoto> deLaClasse(UUID classeId);

    List<PrisePhoto> parStatut(StatutPhoto statut, UUID classeId);

    Map<StatutPhoto, Long> compterParStatut(UUID classeId);
}
