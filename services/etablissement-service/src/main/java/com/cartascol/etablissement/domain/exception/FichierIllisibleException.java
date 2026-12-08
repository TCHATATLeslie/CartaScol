package com.cartascol.etablissement.domain.exception;

public class FichierIllisibleException extends RuntimeException {

    public FichierIllisibleException(String message) {
        super(message);
    }

    public FichierIllisibleException(String message, Throwable cause) {
        super(message, cause);
    }
}
