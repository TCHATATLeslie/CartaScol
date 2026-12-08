package com.cartascol.shooting.domain.model;

import com.cartascol.shooting.domain.exception.DonneeInvalideException;
import com.cartascol.shooting.domain.exception.TransitionInterditeException;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * La photo courante d'un élève et son statut. Toutes les transitions passent par cette classe :
 * une transition non prévue lève TransitionInterditeException.
 */
public final class PrisePhoto {

    static final int NOM_MAX = 210;
    static final int MOTIF_MAX = 300;

    private final UUID id;
    private final UUID eleveId;
    private final UUID classeId;
    private final UUID etablissementId;
    private final String nomEleve;
    private final int version;
    private UUID seanceId;
    private UUID imageId;
    private StatutPhoto statut;
    private String motifRejet;
    private UUID validePar;
    private Instant valideLe;

    private PrisePhoto(UUID id, UUID eleveId, UUID classeId, UUID etablissementId, String nomEleve, UUID seanceId,
                       UUID imageId, StatutPhoto statut, String motifRejet, UUID validePar, Instant valideLe,
                       int version) {
        this.id = id;
        this.eleveId = eleveId;
        this.classeId = classeId;
        this.etablissementId = etablissementId;
        this.nomEleve = nomEleve;
        this.seanceId = seanceId;
        this.imageId = imageId;
        this.statut = statut;
        this.motifRejet = motifRejet;
        this.validePar = validePar;
        this.valideLe = valideLe;
        this.version = version;
    }

    /** Un élève vient d'être importé : il attend sa photo. */
    public static PrisePhoto nouvelle(UUID eleveId, UUID classeId, UUID etablissementId, String nomEleve) {
        if (eleveId == null) {
            throw new DonneeInvalideException("eleveId", "élève obligatoire");
        }
        if (classeId == null) {
            throw new DonneeInvalideException("classeId", "classe obligatoire");
        }
        if (nomEleve == null || nomEleve.isBlank()) {
            throw new DonneeInvalideException("nomEleve", "nom de l'élève obligatoire");
        }
        String nom = nomEleve.trim();
        if (nom.length() > NOM_MAX) {
            nom = nom.substring(0, NOM_MAX);
        }
        return new PrisePhoto(UUID.randomUUID(), eleveId, classeId, etablissementId, nom, null, null,
                StatutPhoto.EN_ATTENTE, null, null, null, 0);
    }

    public static PrisePhoto reconstituer(UUID id, UUID eleveId, UUID classeId, UUID etablissementId, String nomEleve,
                                          UUID seanceId, UUID imageId, StatutPhoto statut, String motifRejet,
                                          UUID validePar, Instant valideLe, int version) {
        return new PrisePhoto(id, eleveId, classeId, etablissementId, nomEleve, seanceId, imageId, statut, motifRejet,
                validePar, valideLe, version);
    }

    /** La photo a été envoyée par l'appli (événement photo.chargee). Possible au début ou après un rejet. */
    public void photoChargee(UUID imageId, UUID seanceId) {
        if (imageId == null) {
            throw new DonneeInvalideException("imageId", "image obligatoire");
        }
        exigerStatut("charger une photo", StatutPhoto.EN_ATTENTE, StatutPhoto.REJETEE);
        this.imageId = imageId;
        if (seanceId != null) {
            this.seanceId = seanceId;
        }
        this.motifRejet = null;
        this.statut = StatutPhoto.CHARGEE;
    }

    /**
     * Le recadrage est terminé (événement photo.traitee).
     *
     * @return false si l'événement concerne une ancienne photo (remplacée depuis) : il est ignoré
     */
    public boolean photoTraitee(UUID imageId, boolean succes, String erreur) {
        if (!Objects.equals(this.imageId, imageId)) {
            return false;
        }
        exigerStatut("enregistrer le traitement", StatutPhoto.CHARGEE);
        if (succes) {
            this.statut = StatutPhoto.A_VALIDER;
        } else {
            this.statut = StatutPhoto.REJETEE;
            this.motifRejet = tronquer("traitement automatique impossible" + (erreur == null ? "" : " : " + erreur));
        }
        return true;
    }

    /** L'opérateur accepte la photo. */
    public void valider(UUID operateurId, Instant quand) {
        if (operateurId == null) {
            throw new DonneeInvalideException("operateur", "opérateur obligatoire");
        }
        exigerStatut("valider", StatutPhoto.A_VALIDER);
        this.statut = StatutPhoto.VALIDEE;
        this.validePar = operateurId;
        this.valideLe = Objects.requireNonNull(quand);
    }

    /** L'opérateur refuse la photo : l'élève devra être repris. */
    public void rejeter(String motif) {
        if (motif == null || motif.isBlank()) {
            throw new DonneeInvalideException("motif", "motif de rejet obligatoire");
        }
        exigerStatut("rejeter", StatutPhoto.A_VALIDER);
        this.statut = StatutPhoto.REJETEE;
        this.motifRejet = tronquer(motif.trim());
    }

    private void exigerStatut(String action, StatutPhoto... autorises) {
        for (StatutPhoto s : autorises) {
            if (statut == s) {
                return;
            }
        }
        throw new TransitionInterditeException("impossible de " + action + " : la photo est au statut " + statut);
    }

    private static String tronquer(String texte) {
        return texte.length() <= MOTIF_MAX ? texte : texte.substring(0, MOTIF_MAX);
    }

    public UUID getId() { return id; }
    public UUID getEleveId() { return eleveId; }
    public UUID getClasseId() { return classeId; }
    public UUID getEtablissementId() { return etablissementId; }
    public String getNomEleve() { return nomEleve; }
    public UUID getSeanceId() { return seanceId; }
    public UUID getImageId() { return imageId; }
    public StatutPhoto getStatut() { return statut; }
    public String getMotifRejet() { return motifRejet; }
    public UUID getValidePar() { return validePar; }
    public Instant getValideLe() { return valideLe; }
    public int getVersion() { return version; }
}
