package com.cartascol.image.application.port.in;

import com.cartascol.image.domain.model.Image;

import java.util.UUID;

public interface ConsulterImagesUseCase {

    Image trouver(UUID imageId);

    /** La photo normalisée (PNG 600x800). Erreur 404 tant qu'elle n'est pas traitée. */
    byte[] photoTraitee(UUID imageId);

    byte[] photoBrute(UUID imageId);
}
