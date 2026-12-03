package com.cartascol.impression.domain.model;

import com.cartascol.impression.domain.exception.DonneeInvalideException;
import com.cartascol.impression.domain.exception.TransitionInterditeException;

import java.time.Instant;
import java.util.UUID;

/** Ordre d'impression d'un lot de cartes, créé quand generation-service publie lot.genere. */
public final class OrdreImpression {

    /** Auteur des changements faits automatiquement (création depuis Kafka). */
    public static final UUID SYSTEME = new UUID(0, 0);
    public static final int COMMENTAIRE_MAX = 500;

    private final UUID id;
    private final UUID lotId;
    private final UUID etablissementId;
    private final int nbCartes;
    private final String cleFichier;
    private final Instant creeLe;
    private UUID imprimeurId;
    private StatutOrdre statut;
    private String commentaire;
    private Instant modifieLe;
    private final int version;

    private OrdreImpression(UUID id, UUID lotId, UUID etablissementId, int nbCartes, String cleFichier,
                            Instant creeLe, UUID imprimeurId, StatutOrdre statut, String commentaire,
                            Instant modifieLe, int version) {
        this.id = id;
        this.lotId = lotId;
        this.etablissementId = etablissementId;
        this.nbCartes = nbCartes;
        this.cleFichier = cleFichier;
        this.creeLe = creeLe;
        this.imprimeurId = imprimeurId;
        this.statut = statut;
        this.commentaire = commentaire;
        this.modifieLe = modifieLe;
        this.version = version;
    }

    public static OrdreImpression pourLot(UUID lotId, UUID etablissementId, int nbCartes, String cleFichier,
                                          Instant quand) {
        if (lotId == null || etablissementId == null) {
            throw new DonneeInvalideException("lotId", "lot et établissement obligatoires");
        }
        if (nbCartes <= 0) {
            throw new DonneeInvalideException("nbCartes", "un ordre d'impression contient au moins une carte");
        }
        if (cleFichier == null || cleFichier.isBlank()) {
            throw new DonneeInvalideException("cleFichier", "le fichier du lot est obligatoire");
        }
        return new OrdreImpression(UUID.randomUUID(), lotId, etablissementId, nbCartes, cleFichier, quand, null,
                StatutOrdre.A_IMPRIMER, null, quand, 0);
    }

    public static OrdreImpression reconstituer(UUID id, UUID lotId, UUID etablissementId, int nbCartes,
                                               String cleFichier, Instant creeLe, UUID imprimeurId,
                                               StatutOrdre statut, String commentaire, Instant modifieLe,
                                               int version) {
        return new OrdreImpression(id, lotId, etablissementId, nbCartes, cleFichier, creeLe, imprimeurId, statut,
                commentaire, modifieLe, version);
    }

    /** Première ligne de l'historique. */
    public ChangementStatut creation() {
        return new ChangementStatut(id, null, StatutOrdre.A_IMPRIMER, SYSTEME, creeLe, "lot généré");
    }

    /**
     * Change le statut en respectant le cycle de vie. Une anomalie doit être expliquée.
     * Le premier imprimeur qui passe l'ordre EN_COURS en devient responsable.
     */
    public ChangementStatut changerStatut(StatutOrdre nouveau, UUID auteur, String texte, Instant quand) {
        if (nouveau == null) {
            throw new DonneeInvalideException("statut", "nouveau statut obligatoire");
        }
        if (!statut.peutPasserA(nouveau)) {
            throw new TransitionInterditeException("impossible de passer de " + statut + " à " + nouveau
                    + " (possibles : " + statut.suivants() + ")");
        }
        String propre = texte == null || texte.isBlank() ? null : texte.strip();
        if (nouveau == StatutOrdre.ANOMALIE && propre == null) {
            throw new DonneeInvalideException("commentaire", "décrire l'anomalie (cartes abîmées, fichier illisible...)");
        }
        if (propre != null && propre.length() > COMMENTAIRE_MAX) {
            propre = propre.substring(0, COMMENTAIRE_MAX);
        }
        StatutOrdre ancien = statut;
        if (ancien == StatutOrdre.A_IMPRIMER) {
            imprimeurId = auteur;
        }
        statut = nouveau;
        commentaire = propre;
        modifieLe = quand;
        return new ChangementStatut(id, ancien, nouveau, auteur, quand, propre);
    }

    public UUID getId() { return id; }
    public UUID getLotId() { return lotId; }
    public UUID getEtablissementId() { return etablissementId; }
    public int getNbCartes() { return nbCartes; }
    public String getCleFichier() { return cleFichier; }
    public Instant getCreeLe() { return creeLe; }
    public UUID getImprimeurId() { return imprimeurId; }
    public StatutOrdre getStatut() { return statut; }
    public String getCommentaire() { return commentaire; }
    public Instant getModifieLe() { return modifieLe; }
    public int getVersion() { return version; }
}
