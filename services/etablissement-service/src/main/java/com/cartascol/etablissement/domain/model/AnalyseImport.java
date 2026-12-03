package com.cartascol.etablissement.domain.model;

import java.util.List;

public record AnalyseImport(int nbLignes, List<Eleve> elevesValides, List<Classe> nouvellesClasses,
                            List<ErreurLigne> erreurs) {

    public AnalyseImport {
        elevesValides = List.copyOf(elevesValides);
        nouvellesClasses = List.copyOf(nouvellesClasses);
        erreurs = List.copyOf(erreurs);
    }
}
