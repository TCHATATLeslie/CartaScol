package com.cartascol.image.application.port.in;

import java.util.UUID;

public interface TraiterPhotoUseCase {

    /** Recadre et normalise la photo. Appelé par la file RabbitMQ ; sans effet si c'est déjà fait. */
    void traiter(UUID imageId);
}
