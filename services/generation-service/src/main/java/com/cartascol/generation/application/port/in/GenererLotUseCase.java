package com.cartascol.generation.application.port.in;

import java.util.UUID;

public interface GenererLotUseCase {

    /** Produit toutes les cartes du lot et le fichier final. Appelé par la file RabbitMQ. */
    void generer(UUID lotId);
}
