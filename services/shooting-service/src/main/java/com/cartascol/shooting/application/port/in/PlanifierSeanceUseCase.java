package com.cartascol.shooting.application.port.in;

import com.cartascol.shooting.domain.model.Seance;

import java.time.LocalDate;
import java.util.UUID;

public interface PlanifierSeanceUseCase {

    Seance planifier(UUID etablissementId, UUID classeId, UUID photographeId, LocalDate datePrevue);
}
