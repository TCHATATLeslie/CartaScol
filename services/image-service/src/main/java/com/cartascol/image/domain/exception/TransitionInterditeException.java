package com.cartascol.image.domain.exception;

/** Changement de statut interdit, par exemple terminer un traitement jamais commencé (réponse 409). */
public class TransitionInterditeException extends RuntimeException {

    public TransitionInterditeException(String message) {
        super(message);
    }
}
