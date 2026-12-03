package com.cartascol.image.application.port.out;

import com.cartascol.image.domain.model.Image;

import java.util.Optional;
import java.util.UUID;

public interface ImageRepository {

    /** Crée ou met à jour l'image, dans sa propre transaction. */
    void enregistrer(Image image);

    Optional<Image> trouver(UUID id);
}
