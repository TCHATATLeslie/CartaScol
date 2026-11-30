package com.cartascol.events;

/** Noms des topics Kafka. Utiliser ces constantes plutôt que des chaînes en dur. */
public final class Topics {
    public static final String ELEVES_IMPORTES = "eleves.importes";
    public static final String PHOTO_CHARGEE = "photo.chargee";
    public static final String PHOTO_TRAITEE = "photo.traitee";
    public static final String PHOTO_VALIDEE = "photo.validee";
    public static final String LOT_GENERE = "lot.genere";

    private Topics() {
    }
}
