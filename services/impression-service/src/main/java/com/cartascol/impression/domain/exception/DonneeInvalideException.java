package com.cartascol.impression.domain.exception;

/** Une donnée ne respecte pas une règle métier (réponse 400). */
public class DonneeInvalideException extends RuntimeException {

    private final String champ;

    public DonneeInvalideException(String champ, String message) {
        super(message);
        this.champ = champ;
    }

    public String getChamp() {
        return champ;
    }
}
