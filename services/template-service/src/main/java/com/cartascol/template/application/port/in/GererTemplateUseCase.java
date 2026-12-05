package com.cartascol.template.application.port.in;

import com.cartascol.template.domain.model.Apparence;
import com.cartascol.template.domain.model.Template;

import java.util.UUID;

public interface GererTemplateUseCase {

    /** Crée la version 1 d'un modèle, en brouillon. */
    Template creer(UUID etablissementId, String nom, Apparence apparence);

    /** Modifie un brouillon (409 si la version est publiée ou archivée). */
    Template modifier(UUID templateId, int numero, String nom, Apparence apparence);

    /** Publie la version et archive celle qui était publiée avant elle. */
    Template publier(UUID templateId, int numero);

    /** Crée le brouillon suivant à partir de la dernière version du modèle. */
    Template nouvelleVersion(UUID templateId);
}
