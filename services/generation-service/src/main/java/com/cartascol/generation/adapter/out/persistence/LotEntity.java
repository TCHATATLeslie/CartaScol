package com.cartascol.generation.adapter.out.persistence;

import com.cartascol.generation.domain.model.FormatLot;
import com.cartascol.generation.domain.model.Lot;
import com.cartascol.generation.domain.model.StatutLot;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "lot")
class LotEntity {

    @Id
    UUID id;

    @Column(name = "etablissement_id", nullable = false)
    UUID etablissementId;

    @Column(name = "nom_etablissement", nullable = false)
    String nomEtablissement;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "lot_classe", joinColumns = @JoinColumn(name = "lot_id"))
    @Column(name = "classe_id")
    Set<UUID> classeIds = new HashSet<>();

    @Column(name = "template_id", nullable = false)
    String templateId;

    @Column(name = "template_version", nullable = false)
    int templateVersion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    FormatLot format;

    @Column(name = "nb_cartes", nullable = false)
    int nbCartes;

    /** Une tâche = une carte (voir Lot). */
    @Column(name = "nb_taches_total", nullable = false)
    int nbTachesTotal;

    @Column(name = "nb_taches_finies", nullable = false)
    int nbTachesFinies;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    StatutLot statut;

    @Column(name = "cle_fichier")
    String cleFichier;

    @Column(name = "demande_par", nullable = false)
    UUID demandePar;

    @Column(name = "cree_le", nullable = false)
    Instant creeLe;

    @Column(name = "termine_le")
    Instant termineLe;

    protected LotEntity() {
    }

    LotEntity(Lot l) {
        this.id = l.getId();
        this.etablissementId = l.getEtablissementId();
        this.nomEtablissement = l.getNomEtablissement();
        this.classeIds = new HashSet<>(l.getClasseIds());
        this.templateId = l.getTemplateId();
        this.templateVersion = l.getTemplateVersion();
        this.format = l.getFormat();
        this.nbCartes = l.getNbCartes();
        this.nbTachesTotal = l.getNbCartes();
        this.demandePar = l.getDemandePar();
        this.creeLe = l.getCreeLe();
        copier(l);
    }

    void copier(Lot l) {
        this.nbTachesFinies = l.getNbTachesFinies();
        this.statut = l.getStatut();
        this.cleFichier = l.getCleFichier();
        this.termineLe = l.getTermineLe();
    }

    Lot versDomaine() {
        return Lot.reconstituer(id, etablissementId, nomEtablissement, classeIds, templateId, templateVersion, format,
                nbCartes, demandePar, creeLe, nbTachesFinies, statut, cleFichier, termineLe);
    }
}
