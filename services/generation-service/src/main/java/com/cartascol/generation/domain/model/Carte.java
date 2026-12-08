package com.cartascol.generation.domain.model;

import java.util.UUID;

/** La carte d'un élève dans un lot. */
public final class Carte {

    public static final int NOM_MAX = 210;

    private final UUID id;
    private final UUID lotId;
    private final UUID eleveId;
    private final UUID etablissementId;
    private final UUID imageId;
    private final String nomComplet;
    private final String matricule;
    private final String anneeScolaire;
    private StatutCarte statut;

    private Carte(UUID id, UUID lotId, UUID eleveId, UUID etablissementId, UUID imageId, String nomComplet,
                  String matricule, String anneeScolaire, StatutCarte statut) {
        this.id = id;
        this.lotId = lotId;
        this.eleveId = eleveId;
        this.etablissementId = etablissementId;
        this.imageId = imageId;
        this.nomComplet = nomComplet;
        this.matricule = matricule;
        this.anneeScolaire = anneeScolaire;
        this.statut = statut;
    }

    public static Carte pour(UUID lotId, EleveAvecPhoto eleve, String anneeScolaire) {
        String nom = eleve.nomComplet();
        return new Carte(UUID.randomUUID(), lotId, eleve.eleveId(), eleve.etablissementId(), eleve.imageId(),
                nom.length() > NOM_MAX ? nom.substring(0, NOM_MAX) : nom, eleve.matricule(), anneeScolaire,
                StatutCarte.A_GENERER);
    }

    public static Carte reconstituer(UUID id, UUID lotId, UUID eleveId, UUID etablissementId, UUID imageId,
                                     String nomComplet, String matricule, String anneeScolaire, StatutCarte statut) {
        return new Carte(id, lotId, eleveId, etablissementId, imageId, nomComplet, matricule, anneeScolaire, statut);
    }

    /** Nom du fichier de la carte dans le PDF ou le ZIP : le matricule, unique dans l'établissement. */
    public String nomFichier() {
        return matricule.replaceAll("[^A-Za-z0-9_-]", "_") + ".png";
    }

    public void generee() {
        statut = StatutCarte.GENEREE;
    }

    public void echec() {
        statut = StatutCarte.ECHEC;
    }

    public UUID getId() { return id; }
    public UUID getLotId() { return lotId; }
    public UUID getEleveId() { return eleveId; }
    public UUID getEtablissementId() { return etablissementId; }
    public UUID getImageId() { return imageId; }
    public String getNomComplet() { return nomComplet; }
    public String getMatricule() { return matricule; }
    public String getAnneeScolaire() { return anneeScolaire; }
    public StatutCarte getStatut() { return statut; }
}
