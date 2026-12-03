package com.cartascol.impression.domain.exception;

/** Changement de statut interdit, par exemple livrer un lot pas encore imprimé (réponse 409). */
public class TransitionInterditeException extends RuntimeException {

    public TransitionInterditeException(String message) {
        super(message);
    }
}
