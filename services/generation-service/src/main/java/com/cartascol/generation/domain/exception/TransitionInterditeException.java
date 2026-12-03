package com.cartascol.generation.domain.exception;

/** Changement de statut interdit, par exemple terminer un lot jamais démarré (réponse 409). */
public class TransitionInterditeException extends RuntimeException {

    public TransitionInterditeException(String message) {
        super(message);
    }
}
