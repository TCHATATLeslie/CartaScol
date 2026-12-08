package com.cartascol.shooting.application.port.out;

import com.cartascol.shooting.domain.model.Seance;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SeanceRepository {

    void enregistrer(Seance seance);

    Optional<Seance> trouver(UUID id);

    List<Seance> duPhotographe(UUID photographeId);
}
