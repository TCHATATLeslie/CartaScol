package com.cartascol.shooting.adapter.out.persistence;

import com.cartascol.shooting.domain.model.PrisePhoto;
import com.cartascol.shooting.domain.model.StatutPhoto;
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
@Table(name = "prise_photo")
class PrisePhotoEntity {

    @Id
    UUID id;

    @Column(name = "eleve_id", nullable = false, unique = true)
    UUID eleveId;

    @Column(name = "classe_id", nullable = false)
    UUID classeId;

    @Column(name = "etablissement_id")
    UUID etablissementId;

    @Column(name = "nom_eleve", nullable = false)
    String nomEleve;

    @Column(name = "seance_id")
    UUID seanceId;

    @Column(name = "image_id")
    UUID imageId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    StatutPhoto statut;

    @Column(name = "motif_rejet")
    String motifRejet;

    @Column(name = "valide_par")
    UUID validePar;

    @Column(name = "valide_le")
    Instant valideLe;

    @Column(name = "modifie_le", nullable = false)
    Instant modifieLe;

    /** Verrouillage optimiste : deux opérateurs qui valident la même photo en même temps → le second reçoit 409. */
    @Version
    int version;

    protected PrisePhotoEntity() {
    }

    PrisePhotoEntity(PrisePhoto p) {
        this.id = p.getId();
        this.eleveId = p.getEleveId();
        this.classeId = p.getClasseId();
        this.etablissementId = p.getEtablissementId();
        this.nomEleve = p.getNomEleve();
        copier(p);
    }

    /** Recopie l'état qui change au fil du parcours de la photo. */
    void copier(PrisePhoto p) {
        this.seanceId = p.getSeanceId();
        this.imageId = p.getImageId();
        this.statut = p.getStatut();
        this.motifRejet = p.getMotifRejet();
        this.validePar = p.getValidePar();
        this.valideLe = p.getValideLe();
        this.modifieLe = Instant.now();
    }

    PrisePhoto versDomaine() {
        return PrisePhoto.reconstituer(id, eleveId, classeId, etablissementId, nomEleve, seanceId, imageId, statut,
                motifRejet, validePar, valideLe, version);
    }
}
