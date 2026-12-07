package com.cartascol.template.application.port.out;

import com.cartascol.template.domain.model.Template;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TemplateRepository {

    /** Crée ou met à jour une version (contrôle de version : 409 si quelqu'un l'a modifiée entre-temps). */
    void enregistrer(Template template);

    Optional<Template> trouver(UUID templateId, int numero);

    /** Version au numéro le plus élevé, quel que soit son statut. */
    Optional<Template> derniereVersion(UUID templateId);

    Optional<Template> versionPubliee(UUID templateId);

    /** Dernière version de chaque modèle de l'établissement. */
    List<Template> listerParEtablissement(UUID etablissementId);
}
