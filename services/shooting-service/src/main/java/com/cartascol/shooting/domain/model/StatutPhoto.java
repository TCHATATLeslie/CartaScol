package com.cartascol.shooting.domain.model;

/**
 * Cycle de vie de la photo d'un élève :
 * EN_ATTENTE → CHARGEE → A_VALIDER → VALIDEE, ou REJETEE (l'élève doit être repris en photo).
 */
public enum StatutPhoto {
    EN_ATTENTE, CHARGEE, A_VALIDER, VALIDEE, REJETEE
}
