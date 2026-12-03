package com.cartascol.generation.domain.model;

import com.cartascol.generation.domain.exception.DonneeInvalideException;
import com.cartascol.generation.domain.exception.TransitionInterditeException;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Un lot de cartes à imprimer pour une ou plusieurs classes.
 * Une « tâche » = une carte : nbTachesFinies / nbTachesTotal donne la progression.
 */
public final class Lot {

    public static final String MODELE_STANDARD = "standard";
    public static final int VERSION_MODELE = 1;
    private static final Pattern ANNEE = Pattern.compile("(\\d{4})-(\\d{4})");

    private final UUID id;
    private final UUID etablissementId;
    private final String nomEtablissement;
    private final Set<UUID> classeIds;
    private final String templateId;
    private final int templateVersion;
    private final FormatLot format;
    private final int nbCartes;
    private final UUID demandePar;
    private final Instant creeLe;
    private int nbTachesFinies;
    private StatutLot statut;
    private String cleFichier;
    private Instant termineLe;

    private Lot(UUID id, UUID etablissementId, String nomEtablissement, Set<UUID> classeIds, String templateId,
                int templateVersion, FormatLot format, int nbCartes, UUID demandePar, Instant creeLe,
                int nbTachesFinies, StatutLot statut, String cleFichier, Instant termineLe) {
        this.id = id;
        this.etablissementId = etablissementId;
        this.nomEtablissement = nomEtablissement;
        this.classeIds = Set.copyOf(classeIds);
        this.templateId = templateId;
        this.templateVersion = templateVersion;
        this.format = format;
        this.nbCartes = nbCartes;
        this.demandePar = demandePar;
        this.creeLe = creeLe;
        this.nbTachesFinies = nbTachesFinies;
        this.statut = statut;
        this.cleFichier = cleFichier;
        this.termineLe = termineLe;
    }

    /** Vérifie l'année scolaire, au format 2026-2027 (deux années qui se suivent). */
    public static void verifierAnnee(String annee) {
        var m = annee == null ? null : ANNEE.matcher(annee);
        if (m == null || !m.matches() || Integer.parseInt(m.group(2)) != Integer.parseInt(m.group(1)) + 1) {
            throw new DonneeInvalideException("anneeScolaire", "année scolaire attendue au format 2026-2027");
        }
    }

    public static Lot demander(UUID etablissementId, String nomEtablissement, Set<UUID> classeIds, FormatLot format,
                               int nbCartes, UUID demandePar, Instant quand) {
        if (etablissementId == null) {
            throw new DonneeInvalideException("etablissementId", "l'établissement est obligatoire");
        }
        if (nomEtablissement == null || nomEtablissement.isBlank()) {
            throw new DonneeInvalideException("nomEtablissement", "le nom de l'établissement est obligatoire");
        }
        if (classeIds == null || classeIds.isEmpty()) {
            throw new DonneeInvalideException("classeIds", "choisir au moins une classe");
        }
        if (format == null) {
            throw new DonneeInvalideException("format", "format PDF ou PNG obligatoire");
        }
        if (nbCartes <= 0) {
            throw new DonneeInvalideException("classeIds", "aucun élève de ces classes n'a de photo validée");
        }
        return new Lot(UUID.randomUUID(), etablissementId, nomEtablissement.strip(), classeIds, MODELE_STANDARD,
                VERSION_MODELE, format, nbCartes, demandePar, quand, 0, StatutLot.EN_ATTENTE, null, null);
    }

    public static Lot reconstituer(UUID id, UUID etablissementId, String nomEtablissement, Set<UUID> classeIds,
                                   String templateId, int templateVersion, FormatLot format, int nbCartes,
                                   UUID demandePar, Instant creeLe, int nbTachesFinies, StatutLot statut,
                                   String cleFichier, Instant termineLe) {
        return new Lot(id, etablissementId, nomEtablissement, classeIds, templateId, templateVersion, format,
                nbCartes, demandePar, creeLe, nbTachesFinies, statut, cleFichier, termineLe);
    }

    /** Clé du fichier final dans le bucket « cartes ». */
    public String cleFichierPrevue() {
        return id + "/lot." + format.extension();
    }

    public boolean estTermine() {
        return statut == StatutLot.GENERE || statut == StatutLot.ECHEC;
    }

    /** Démarrage, ou redémarrage complet après une panne (la progression repart de zéro). */
    public void demarrer() {
        if (estTermine()) {
            throw new TransitionInterditeException("lot déjà terminé (" + statut + ")");
        }
        statut = StatutLot.EN_COURS;
        nbTachesFinies = 0;
    }

    public void carteTraitee() {
        exigerEnCours();
        if (nbTachesFinies >= nbCartes) {
            throw new TransitionInterditeException("toutes les cartes du lot sont déjà traitées");
        }
        nbTachesFinies++;
    }

    /** Fin du lot : GENERE si au moins une carte a pu être produite, sinon ECHEC. */
    public void terminer(List<Carte> cartes, String cleFichier, Instant quand) {
        exigerEnCours();
        if (nbTachesFinies != nbCartes) {
            throw new TransitionInterditeException("il reste " + (nbCartes - nbTachesFinies) + " cartes à traiter");
        }
        boolean auMoinsUne = cartes.stream().anyMatch(c -> c.getStatut() == StatutCarte.GENEREE);
        this.statut = auMoinsUne ? StatutLot.GENERE : StatutLot.ECHEC;
        this.cleFichier = auMoinsUne ? cleFichier : null;
        this.termineLe = quand;
    }

    public int pourcentage() {
        return nbTachesFinies * 100 / nbCartes;
    }

    private void exigerEnCours() {
        if (statut != StatutLot.EN_COURS) {
            throw new TransitionInterditeException("le lot n'est pas en cours (" + statut + ")");
        }
    }

    public UUID getId() { return id; }
    public UUID getEtablissementId() { return etablissementId; }
    public String getNomEtablissement() { return nomEtablissement; }
    public Set<UUID> getClasseIds() { return classeIds; }
    public String getTemplateId() { return templateId; }
    public int getTemplateVersion() { return templateVersion; }
    public FormatLot getFormat() { return format; }
    public int getNbCartes() { return nbCartes; }
    public UUID getDemandePar() { return demandePar; }
    public Instant getCreeLe() { return creeLe; }
    public int getNbTachesFinies() { return nbTachesFinies; }
    public StatutLot getStatut() { return statut; }
    public String getCleFichier() { return cleFichier; }
    public Instant getTermineLe() { return termineLe; }
}
