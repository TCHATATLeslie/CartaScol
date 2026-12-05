package com.cartascol.template.application.port.in;

import com.cartascol.template.domain.model.Template;

import java.util.List;
import java.util.UUID;

public interface ConsulterTemplatesUseCase {

    /** Dernière version de chaque modèle de l'établissement. */
    List<Template> lister(UUID etablissementId);

    /** Une version précise (celle qu'un lot de cartes a utilisée). */
    Template trouver(UUID templateId, int numero);

    /** La version publiée, celle à utiliser pour une nouvelle génération. */
    Template versionPubliee(UUID templateId);
}
