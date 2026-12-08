package com.cartascol.template.domain.model;

import com.cartascol.template.domain.exception.DonneeInvalideException;
import com.cartascol.template.domain.exception.TransitionInterditeException;

import java.time.Instant;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;

/**
 * Modèle de carte scolaire d'un établissement, versionné.
 * Une version publiée est figée pour que les lots déjà générés (templateId + numéro) restent reproductibles :
 * toute modification passe par une nouvelle version en brouillon.
 */
public final class Template {

    public static final int NOM_MIN = 3;
    public static final int NOM_MAX = 80;
    /** Sans ces champs, la carte ne permet pas d'identifier l'élève. */
    public static final Set<ChampCarte> CHAMPS_OBLIGATOIRES = EnumSet.of(ChampCarte.NOM_COMPLET, ChampCarte.MATRICULE);

    private final UUID templateId;
    private final int numero;
    private final UUID etablissementId;
    private final Instant creeLe;
    private String nom;
    private Apparence apparence;
    private StatutTemplate statut;
    private Instant modifieLe;
    private final int version;

    private Template(UUID templateId, int numero, UUID etablissementId, String nom, Apparence apparence,
                     StatutTemplate statut, Instant creeLe, Instant modifieLe, int version) {
        this.templateId = templateId;
        this.numero = numero;
        this.etablissementId = etablissementId;
        this.nom = nom;
        this.apparence = apparence;
        this.statut = statut;
        this.creeLe = creeLe;
        this.modifieLe = modifieLe;
        this.version = version;
    }

    public static Template creer(UUID etablissementId, String nom, Apparence apparence, Instant quand) {
        if (etablissementId == null) {
            throw new DonneeInvalideException("etablissementId", "établissement obligatoire");
        }
        return new Template(UUID.randomUUID(), 1, etablissementId, nomValide(nom), apparenceValide(apparence),
                StatutTemplate.BROUILLON, quand, quand, 0);
    }

    public static Template reconstituer(UUID templateId, int numero, UUID etablissementId, String nom,
                                        Apparence apparence, StatutTemplate statut, Instant creeLe,
                                        Instant modifieLe, int version) {
        return new Template(templateId, numero, etablissementId, nom, apparence, statut, creeLe, modifieLe, version);
    }

    /** Seul un brouillon se modifie. */
    public void modifier(String nouveauNom, Apparence nouvelleApparence, Instant quand) {
        if (statut != StatutTemplate.BROUILLON) {
            throw new TransitionInterditeException("la version " + numero + " est " + statut
                    + " : créer une nouvelle version pour la modifier");
        }
        nom = nomValide(nouveauNom);
        apparence = apparenceValide(nouvelleApparence);
        modifieLe = quand;
    }

    /** Fige la version. Une carte publiée doit au minimum afficher le nom et le matricule. */
    public void publier(Instant quand) {
        verifierTransition(StatutTemplate.PUBLIE);
        if (!apparence.champs().containsAll(CHAMPS_OBLIGATOIRES)) {
            throw new DonneeInvalideException("champs", "une carte publiée doit afficher " + CHAMPS_OBLIGATOIRES);
        }
        statut = StatutTemplate.PUBLIE;
        modifieLe = quand;
    }

    /** Retire une version publiée, par exemple quand une version plus récente la remplace. */
    public void archiver(Instant quand) {
        verifierTransition(StatutTemplate.ARCHIVE);
        statut = StatutTemplate.ARCHIVE;
        modifieLe = quand;
    }

    /** Brouillon suivant (numéro + 1), qui reprend le nom et l'apparence de cette version. */
    public Template nouvelleVersion(Instant quand) {
        if (statut == StatutTemplate.BROUILLON) {
            throw new TransitionInterditeException("la version " + numero
                    + " est encore un brouillon : la modifier directement");
        }
        return new Template(templateId, numero + 1, etablissementId, nom, apparence, StatutTemplate.BROUILLON,
                quand, quand, 0);
    }

    private void verifierTransition(StatutTemplate nouveau) {
        if (!statut.peutPasserA(nouveau)) {
            throw new TransitionInterditeException("impossible de passer de " + statut + " à " + nouveau
                    + " (possibles : " + statut.suivants() + ")");
        }
    }

    private static String nomValide(String nom) {
        String propre = nom == null ? "" : nom.strip();
        if (propre.length() < NOM_MIN || propre.length() > NOM_MAX) {
            throw new DonneeInvalideException("nom", "le nom doit faire entre " + NOM_MIN + " et " + NOM_MAX
                    + " caractères");
        }
        return propre;
    }

    private static Apparence apparenceValide(Apparence apparence) {
        if (apparence == null) {
            throw new DonneeInvalideException("apparence", "apparence obligatoire");
        }
        return apparence;
    }

    public UUID getTemplateId() { return templateId; }
    public int getNumero() { return numero; }
    public UUID getEtablissementId() { return etablissementId; }
    public String getNom() { return nom; }
    public Apparence getApparence() { return apparence; }
    public StatutTemplate getStatut() { return statut; }
    public Instant getCreeLe() { return creeLe; }
    public Instant getModifieLe() { return modifieLe; }
    public int getVersion() { return version; }
}
