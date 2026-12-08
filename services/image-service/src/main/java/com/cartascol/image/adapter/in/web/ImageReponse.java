package com.cartascol.image.adapter.in.web;

import com.cartascol.image.domain.model.Image;
import com.cartascol.image.domain.model.StatutImage;

import java.time.Instant;
import java.util.UUID;

/** Informations d'une image renvoyées en JSON (sans les clés de stockage internes). */
public record ImageReponse(UUID id, UUID eleveId, UUID seanceId, StatutImage statut, int largeur, int hauteur,
                           Double scoreQualite, String erreur, Instant recuLe, Instant traiteLe) {

    static ImageReponse de(Image i) {
        return new ImageReponse(i.getId(), i.getEleveId(), i.getSeanceId(), i.getStatut(), i.getLargeur(),
                i.getHauteur(), i.getScoreQualite(), i.getErreur(), i.getRecuLe(), i.getTraiteLe());
    }
}
