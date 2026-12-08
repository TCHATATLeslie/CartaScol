package com.cartascol.template.domain.exception;

/** Action interdite dans l'état actuel du modèle, par exemple modifier une version publiée (réponse 409). */
public class TransitionInterditeException extends RuntimeException {

    public TransitionInterditeException(String message) {
        super(message);
    }
}
