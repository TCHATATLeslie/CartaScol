package com.cartascol.generation.application.port.out;

import com.cartascol.generation.domain.model.DonneesCarte;

/** Dessine une carte (modèle « standard ») et la renvoie en PNG. */
public interface RenduCarte {

    byte[] rendre(DonneesCarte donnees);
}
