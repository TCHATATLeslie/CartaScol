package com.cartascol.template.application.service;

import com.cartascol.template.application.port.in.ConsulterTemplatesUseCase;
import com.cartascol.template.application.port.in.GererTemplateUseCase;
import com.cartascol.template.application.port.out.TemplateRepository;
import com.cartascol.template.domain.exception.RessourceIntrouvableException;
import com.cartascol.template.domain.model.Apparence;
import com.cartascol.template.domain.model.Template;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Pas de @Transactional ici : MongoDB n'a pas de gestionnaire de transactions sans replica set.
 * Chaque opération écrit un seul document, sauf la publication (voir publier()).
 */
@Service
public class TemplateService implements GererTemplateUseCase, ConsulterTemplatesUseCase {

    private final TemplateRepository templates;
    private final Clock horloge;

    public TemplateService(TemplateRepository templates, Clock horloge) {
        this.templates = templates;
        this.horloge = horloge;
    }

    @Override
    public Template creer(UUID etablissementId, String nom, Apparence apparence) {
        Template template = Template.creer(etablissementId, nom, apparence, horloge.instant());
        templates.enregistrer(template);
        return template;
    }

    @Override
    public Template modifier(UUID templateId, int numero, String nom, Apparence apparence) {
        Template template = charger(templateId, numero);
        template.modifier(nom, apparence, horloge.instant());
        templates.enregistrer(template);
        return template;
    }

    /**
     * La nouvelle version est enregistrée publiée AVANT d'archiver l'ancienne :
     * en cas de panne entre les deux écritures, il reste au moins une version publiée.
     */
    @Override
    public Template publier(UUID templateId, int numero) {
        Template template = charger(templateId, numero);
        Optional<Template> ancienne = templates.versionPubliee(templateId);
        Instant maintenant = horloge.instant();

        template.publier(maintenant);
        templates.enregistrer(template);

        ancienne.filter(a -> a.getNumero() != numero).ifPresent(a -> {
            a.archiver(maintenant);
            templates.enregistrer(a);
        });
        return template;
    }

    @Override
    public Template nouvelleVersion(UUID templateId) {
        Template derniere = templates.derniereVersion(templateId)
                .orElseThrow(() -> introuvable(templateId));
        Template suivante = derniere.nouvelleVersion(horloge.instant());
        templates.enregistrer(suivante);
        return suivante;
    }

    @Override
    public List<Template> lister(UUID etablissementId) {
        return templates.listerParEtablissement(etablissementId);
    }

    @Override
    public Template trouver(UUID templateId, int numero) {
        return charger(templateId, numero);
    }

    @Override
    public Template versionPubliee(UUID templateId) {
        return templates.versionPubliee(templateId)
                .orElseThrow(() -> new RessourceIntrouvableException(
                        "aucune version publiée pour le modèle " + templateId));
    }

    private Template charger(UUID templateId, int numero) {
        return templates.trouver(templateId, numero)
                .orElseThrow(() -> new RessourceIntrouvableException(
                        "modèle introuvable : " + templateId + " version " + numero));
    }

    private static RessourceIntrouvableException introuvable(UUID templateId) {
        return new RessourceIntrouvableException("modèle introuvable : " + templateId);
    }
}
