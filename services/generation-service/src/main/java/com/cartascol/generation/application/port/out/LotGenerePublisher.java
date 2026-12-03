package com.cartascol.generation.application.port.out;

import com.cartascol.events.LotGenere;

/** Prévient impression-service et notification-service que le fichier du lot est prêt. */
public interface LotGenerePublisher {

    void publier(LotGenere payload);
}
