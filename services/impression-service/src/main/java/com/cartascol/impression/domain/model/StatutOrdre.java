package com.cartascol.impression.domain.model;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Cycle de vie d'un ordre d'impression :
 * A_IMPRIMER → EN_COURS → IMPRIME → LIVRE, avec ANOMALIE possible pendant ou après l'impression,
 * puis reprise (ANOMALIE → EN_COURS).
 */
public enum StatutOrdre {
    A_IMPRIMER, EN_COURS, IMPRIME, LIVRE, ANOMALIE;

    private static final Map<StatutOrdre, Set<StatutOrdre>> SUIVANTS = Map.of(
            A_IMPRIMER, EnumSet.of(EN_COURS),
            EN_COURS, EnumSet.of(IMPRIME, ANOMALIE),
            IMPRIME, EnumSet.of(LIVRE, ANOMALIE),
            ANOMALIE, EnumSet.of(EN_COURS),
            LIVRE, EnumSet.noneOf(StatutOrdre.class));

    public boolean peutPasserA(StatutOrdre suivant) {
        return SUIVANTS.get(this).contains(suivant);
    }

    public Set<StatutOrdre> suivants() {
        return SUIVANTS.get(this);
    }
}
