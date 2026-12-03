package com.cartascol.generation.application.port.out;

import java.util.UUID;

/** File RabbitMQ de génération : le lot est produit en arrière-plan. */
public interface FileGeneration {

    void demander(UUID lotId);
}
