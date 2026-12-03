package com.cartascol.etablissement.domain.exception;

public class ClasseInvalideException extends DonneeInvalideException {

    public ClasseInvalideException(String champ, String message) {
        super(champ, message);
    }
}
