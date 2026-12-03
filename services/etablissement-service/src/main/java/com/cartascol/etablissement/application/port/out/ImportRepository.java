package com.cartascol.etablissement.application.port.out;

import com.cartascol.etablissement.domain.model.RapportImport;

import java.util.Optional;
import java.util.UUID;

public interface ImportRepository {

    void enregistrer(RapportImport rapport);

    Optional<RapportImport> trouver(UUID id);
}
