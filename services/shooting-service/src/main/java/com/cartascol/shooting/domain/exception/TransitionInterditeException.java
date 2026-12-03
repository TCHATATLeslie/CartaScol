package com.cartascol.shooting.domain.exception;

/** Changement de statut interdit, par exemple valider une photo pas encore traitée (réponse 409). */
public class TransitionInterditeException extends RuntimeException {

    public TransitionInterditeException(String message) {
        super(message);
    }
}
