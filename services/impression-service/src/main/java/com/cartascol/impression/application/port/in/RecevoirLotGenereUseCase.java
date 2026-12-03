package com.cartascol.impression.application.port.in;

import com.cartascol.events.LotGenere;

import java.util.UUID;

public interface RecevoirLotGenereUseCase {

    /** Crée l'ordre d'impression du lot. Un même événement ou un même lot n'en crée qu'un. */
    void lotGenere(UUID eventId, LotGenere payload);
}
