package com.cartascol.etablissement.domain.exception;

public class EtablissementInvalideException extends DonneeInvalideException {

    public EtablissementInvalideException(String champ, String message) {
        super(champ, message);
    }
}