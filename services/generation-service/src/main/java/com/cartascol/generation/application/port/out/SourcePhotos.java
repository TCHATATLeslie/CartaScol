package com.cartascol.generation.application.port.out;

import java.util.UUID;

/** Lecture des photos normalisées produites par image-service (bucket photos-traitees). */
public interface SourcePhotos {

    byte[] photoTraitee(UUID etablissementId, UUID eleveId, UUID imageId);
}
