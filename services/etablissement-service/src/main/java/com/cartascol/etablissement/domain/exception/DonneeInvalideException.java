package com.cartascol.etablissement.domain.exception;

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
