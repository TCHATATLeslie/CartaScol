package com.cartascol.shooting.application.port.in;

import com.cartascol.shooting.domain.model.Avancement;
import com.cartascol.shooting.domain.model.PrisePhoto;
import com.cartascol.shooting.domain.model.Seance;
import com.cartascol.shooting.domain.model.StatutPhoto;

import java.util.List;
import java.util.UUID;

public interface ConsulterShootingUseCase {

    List<Seance> seancesDuPhotographe(UUID photographeId);

    /** Les élèves de la classe de la séance, avec l'état de leur photo. */
    List<PrisePhoto> prisesDeLaSeance(UUID seanceId);

    /** File de travail, par exemple les photos A_VALIDER pour l'opérateur. classeId peut être null. */
    List<PrisePhoto> prisesParStatut(StatutPhoto statut, UUID classeId);

    Avancement avancement(UUID classeId);
}
