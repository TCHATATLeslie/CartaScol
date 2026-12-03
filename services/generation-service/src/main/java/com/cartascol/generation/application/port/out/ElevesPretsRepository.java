package com.cartascol.generation.application.port.out;

import com.cartascol.events.ElevesImportes;
import com.cartascol.generation.domain.model.EleveAvecPhoto;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ElevesPretsRepository {

    /** Ajoute les élèves inconnus (sans photo pour l'instant). */
    void ajouterSiAbsents(UUID etablissementId, List<ElevesImportes.EleveImporte> eleves);

    /** Associe la photo validée à l'élève. Renvoie false si l'élève est inconnu. */
    boolean attacherPhoto(UUID eleveId, UUID imageId);

    /** Les élèves de ces classes qui ont une photo validée, triés par nom. */
    List<EleveAvecPhoto> prets(UUID etablissementId, Collection<UUID> classeIds);
}
