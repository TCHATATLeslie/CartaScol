package com.cartascol.events;

import java.util.UUID;

/** Payload de lot.genere : tous les fichiers du lot sont prêts. */
public record LotGenere(UUID lotId, UUID etablissementId, int nbCartes, String format, String cleFichier) {
}
