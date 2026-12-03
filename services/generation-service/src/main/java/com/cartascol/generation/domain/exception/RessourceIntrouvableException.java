package com.cartascol.generation.domain.exception;

/** L'élément demandé n'existe pas (réponse 404). */
public class RessourceIntrouvableException extends RuntimeException {

    public RessourceIntrouvableException(String message) {
        super(message);
    }
}
