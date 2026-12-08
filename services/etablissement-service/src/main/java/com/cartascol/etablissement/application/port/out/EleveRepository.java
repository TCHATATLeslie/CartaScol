package com.cartascol.etablissement.application.port.out;

import com.cartascol.etablissement.domain.model.Eleve;
import com.cartascol.etablissement.domain.model.PageEleves;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface EleveRepository {

    void enregistrerTout(List<Eleve> eleves);

    /** Parmi les matricules donnés, ceux qui sont déjà en base. */
    Set<String> matriculesExistants(Collection<String> matricules);

    PageEleves deLaClasse(UUID classeId, int page, int taille);
}
