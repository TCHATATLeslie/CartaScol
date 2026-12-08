package com.cartascol.template.domain.model;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Cycle de vie d'une version de modèle :
 * BROUILLON → PUBLIE → ARCHIVE. Seul un brouillon se modifie ; une version publiée est figée.
 */
public enum StatutTemplate {
    BROUILLON, PUBLIE, ARCHIVE;

    private static final Map<StatutTemplate, Set<StatutTemplate>> SUIVANTS = Map.of(
            BROUILLON, EnumSet.of(PUBLIE),
            PUBLIE, EnumSet.of(ARCHIVE),
            ARCHIVE, EnumSet.noneOf(StatutTemplate.class));

    public boolean peutPasserA(StatutTemplate suivant) {
        return SUIVANTS.get(this).contains(suivant);
    }

    public Set<StatutTemplate> suivants() {
        return SUIVANTS.get(this);
    }
}
