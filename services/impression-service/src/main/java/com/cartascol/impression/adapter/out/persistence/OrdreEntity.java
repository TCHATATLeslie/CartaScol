package com.cartascol.impression.adapter.out.persistence;

import com.cartascol.impression.domain.model.OrdreImpression;
import com.cartascol.impression.domain.model.StatutOrdre;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ordre_impression")
class OrdreEntity {

    @Id
    UUID id;

    @Column(name = "lot_id", nullable = false, unique = true)
    UUID lotId;

    @Column(name = "etablissement_id", nullable = false)
    UUID etablissementId;

    @Column(name = "nb_cartes", nullable = false)
    int nbCartes;

    @Column(name = "cle_fichier", nullable = false)
    String cleFichier;

    @Column(name = "imprimeur_id")
    UUID imprimeurId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    StatutOrdre statut;

    String commentaire;

    @Column(name = "cree_le", nullable = false)
    Instant creeLe;

    @Column(name = "modifie_le", nullable = false)
    Instant modifieLe;

    /** Deux imprimeurs qui changent le même ordre en même temps : le second reçoit 409. */
    @Version
    int version;

    protected OrdreEntity() {
    }

    OrdreEntity(OrdreImpression o) {
        this.id = o.getId();
        this.lotId = o.getLotId();
        this.etablissementId = o.getEtablissementId();
        this.nbCartes = o.getNbCartes();
        this.cleFichier = o.getCleFichier();
        this.creeLe = o.getCreeLe();
        copier(o);
    }

    void copier(OrdreImpression o) {
        this.imprimeurId = o.getImprimeurId();
        this.statut = o.getStatut();
        this.commentaire = o.getCommentaire();
        this.modifieLe = o.getModifieLe();
    }

    OrdreImpression versDomaine() {
        return OrdreImpression.reconstituer(id, lotId, etablissementId, nbCartes, cleFichier, creeLe, imprimeurId,
                statut, commentaire, modifieLe, version);
    }
}
