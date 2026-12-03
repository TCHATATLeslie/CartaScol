package com.cartascol.image.application.port.in;

import com.cartascol.image.domain.model.Image;

import java.util.UUID;

public interface RecevoirPhotoUseCase {

    /** Vérifie et stocke la photo brute, puis demande son traitement. seanceId peut être null. */
    Image recevoir(UUID eleveId, UUID etablissementId, UUID seanceId, byte[] contenu);
}
