package com.cartascol.etablissement.domain.model;

import java.util.List;

/** Une page de la liste des élèves d'une classe. */
public record PageEleves(List<Eleve> contenu, int page, int taille, long total) {

    public PageEleves {
        contenu = List.copyOf(contenu);
    }
}