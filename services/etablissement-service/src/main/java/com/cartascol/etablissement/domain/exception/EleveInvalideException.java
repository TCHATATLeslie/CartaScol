package com.cartascol.etablissement.domain.exception;

public class EleveInvalideException extends DonneeInvalideException {

    public EleveInvalideException(String champ, String message) {
        super(champ, message);
    }
}
