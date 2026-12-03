package com.cartascol.image.adapter.out.persistence;

import com.cartascol.image.domain.model.Image;
import com.cartascol.image.domain.model.StatutImage;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "image")
class ImageEntity {

    @Id
    UUID id;

    @Column(name = "eleve_id", nullable = false)
    UUID eleveId;

    @Column(name = "seance_id")
    UUID seanceId;

    @Column(name = "etablissement_id", nullable = false)
    UUID etablissementId;

    @Column(name = "cle_brute", nullable = false)
    String cleBrute;

    @Column(name = "cle_traitee")
    String cleTraitee;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    StatutImage statut;

    Integer largeur;

    Integer hauteur;

    /** NUMERIC(4,3) en base, d'où BigDecimal ici. */
    @Column(name = "score_qualite", precision = 4, scale = 3)
    BigDecimal scoreQualite;

    String erreur;

    @Column(name = "nb_tentatives", nullable = false)
    int nbTentatives;

    @Column(name = "recu_le", nullable = false)
    Instant recuLe;

    @Column(name = "traite_le")
    Instant traiteLe;

    protected ImageEntity() {
    }

    ImageEntity(Image i) {
        this.id = i.getId();
        this.eleveId = i.getEleveId();
        this.seanceId = i.getSeanceId();
        this.etablissementId = i.getEtablissementId();
        this.cleBrute = i.getCleBrute();
        this.largeur = i.getLargeur();
        this.hauteur = i.getHauteur();
        this.recuLe = i.getRecuLe();
        copier(i);
    }

    /** Recopie l'état qui change pendant le traitement. */
    void copier(Image i) {
        this.statut = i.getStatut();
        this.cleTraitee = i.getCleTraitee();
        this.scoreQualite = i.getScoreQualite() == null ? null : BigDecimal.valueOf(i.getScoreQualite());
        this.erreur = i.getErreur();
        this.nbTentatives = i.getNbTentatives();
        this.traiteLe = i.getTraiteLe();
    }

    Image versDomaine() {
        return Image.reconstituer(id, eleveId, seanceId, etablissementId, cleBrute, largeur, hauteur, recuLe, statut,
                cleTraitee, scoreQualite == null ? null : scoreQualite.doubleValue(), erreur, nbTentatives, traiteLe);
    }
}
