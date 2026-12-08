package com.cartascol.image.domain.model;

import com.cartascol.image.domain.exception.DonneeInvalideException;
import com.cartascol.image.domain.exception.TransitionInterditeException;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Une photo envoyée par l'appli de shooting et son traitement.
 * Les fichiers sont dans le stockage S3 ; cet objet garde leurs clés et l'état du traitement.
 */
public final class Image {

    public static final int ERREUR_MAX = 300;

    private final UUID id;
    private final UUID eleveId;
    private final UUID seanceId;
    private final UUID etablissementId;
    private final String cleBrute;
    private final int largeur;
    private final int hauteur;
    private final Instant recuLe;
    private StatutImage statut;
    private String cleTraitee;
    private Double scoreQualite;
    private String erreur;
    private int nbTentatives;
    private Instant traiteLe;

    private Image(UUID id, UUID eleveId, UUID seanceId, UUID etablissementId, String cleBrute, int largeur,
                  int hauteur, Instant recuLe, StatutImage statut, String cleTraitee, Double scoreQualite,
                  String erreur, int nbTentatives, Instant traiteLe) {
        this.id = id;
        this.eleveId = eleveId;
        this.seanceId = seanceId;
        this.etablissementId = etablissementId;
        this.cleBrute = cleBrute;
        this.largeur = largeur;
        this.hauteur = hauteur;
        this.recuLe = recuLe;
        this.statut = statut;
        this.cleTraitee = cleTraitee;
        this.scoreQualite = scoreQualite;
        this.erreur = erreur;
        this.nbTentatives = nbTentatives;
        this.traiteLe = traiteLe;
    }

    /**
     * Photo reçue. La clé de stockage range les fichiers par établissement puis par élève :
     * {etablissementId}/{eleveId}/{imageId}.{extension}
     */
    public static Image recue(UUID eleveId, UUID etablissementId, UUID seanceId, int largeur, int hauteur,
                              String extension, Instant quand) {
        if (eleveId == null) {
            throw new DonneeInvalideException("eleveId", "l'élève est obligatoire");
        }
        if (etablissementId == null) {
            throw new DonneeInvalideException("etablissementId", "l'établissement est obligatoire");
        }
        if (largeur <= 0 || hauteur <= 0) {
            throw new DonneeInvalideException("fichier", "dimensions invalides");
        }
        UUID id = UUID.randomUUID();
        String cle = etablissementId + "/" + eleveId + "/" + id + "." + Objects.requireNonNull(extension);
        return new Image(id, eleveId, seanceId, etablissementId, cle, largeur, hauteur, quand, StatutImage.RECU,
                null, null, null, 0, null);
    }

    public static Image reconstituer(UUID id, UUID eleveId, UUID seanceId, UUID etablissementId, String cleBrute,
                                     int largeur, int hauteur, Instant recuLe, StatutImage statut, String cleTraitee,
                                     Double scoreQualite, String erreur, int nbTentatives, Instant traiteLe) {
        return new Image(id, eleveId, seanceId, etablissementId, cleBrute, largeur, hauteur, recuLe, statut,
                cleTraitee, scoreQualite, erreur, nbTentatives, traiteLe);
    }

    /** Clé de la photo normalisée, toujours en PNG. */
    public String cleTraiteePrevue() {
        return etablissementId + "/" + eleveId + "/" + id + ".png";
    }

    public boolean estTerminee() {
        return statut == StatutImage.TRAITE || statut == StatutImage.ECHEC;
    }

    /** Début (ou nouvel essai) du traitement. */
    public void demarrerTraitement() {
        if (estTerminee()) {
            throw new TransitionInterditeException("traitement déjà terminé (" + statut + ")");
        }
        statut = StatutImage.EN_COURS;
        nbTentatives++;
    }

    public void traitee(String cleTraitee, double score, Instant quand) {
        exigerEnCours();
        if (score < 0 || score > 1) {
            throw new DonneeInvalideException("scoreQualite", "le score doit être entre 0 et 1");
        }
        this.statut = StatutImage.TRAITE;
        this.cleTraitee = Objects.requireNonNull(cleTraitee);
        this.scoreQualite = Math.round(score * 1000) / 1000.0;
        this.traiteLe = quand;
    }

    public void echec(String raison, Instant quand) {
        exigerEnCours();
        String texte = raison == null || raison.isBlank() ? "erreur inconnue" : raison.strip();
        this.statut = StatutImage.ECHEC;
        this.erreur = texte.length() > ERREUR_MAX ? texte.substring(0, ERREUR_MAX) : texte;
        this.traiteLe = quand;
    }

    private void exigerEnCours() {
        if (statut != StatutImage.EN_COURS) {
            throw new TransitionInterditeException("le traitement n'est pas en cours (" + statut + ")");
        }
    }

    public UUID getId() { return id; }
    public UUID getEleveId() { return eleveId; }
    public UUID getSeanceId() { return seanceId; }
    public UUID getEtablissementId() { return etablissementId; }
    public String getCleBrute() { return cleBrute; }
    public int getLargeur() { return largeur; }
    public int getHauteur() { return hauteur; }
    public Instant getRecuLe() { return recuLe; }
    public StatutImage getStatut() { return statut; }
    public String getCleTraitee() { return cleTraitee; }
    public Double getScoreQualite() { return scoreQualite; }
    public String getErreur() { return erreur; }
    public int getNbTentatives() { return nbTentatives; }
    public Instant getTraiteLe() { return traiteLe; }
}
