package com.cartascol.image.application.port.out;

import java.util.UUID;

/** File de travail RabbitMQ : le traitement se fait en arrière-plan, l'appli n'attend pas. */
public interface FileTraitement {

    void demander(UUID imageId);
}
