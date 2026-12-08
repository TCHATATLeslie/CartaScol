package com.cartascol.shooting.application.port.in;

import com.cartascol.shooting.domain.model.PrisePhoto;

import java.util.UUID;

public interface ValiderPhotoUseCase {

    PrisePhoto valider(UUID priseId, UUID operateurId);

    PrisePhoto rejeter(UUID priseId, String motif);
}
