package com.cartascol.etablissement.adapter.out.persistence;

import com.cartascol.etablissement.application.port.out.ImportRepository;
import com.cartascol.etablissement.domain.model.ErreurLigne;
import com.cartascol.etablissement.domain.model.RapportImport;
import com.cartascol.etablissement.domain.model.StatutImport;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
class ImportAdapter implements ImportRepository {

    private final EntityManager em;
    private final ImportElevesJpaRepository jpa;

    ImportAdapter(EntityManager em, ImportElevesJpaRepository jpa) {
        this.em = em;
        this.jpa = jpa;
    }

    @Override
    public void enregistrer(RapportImport r) {
        var entite = new ImportElevesEntity(r.id(), r.etablissementId(), r.fichier(), r.nbLignes(), r.erreurs().size(),
                r.statut().name(), r.creeLe());
        r.erreurs().forEach(e -> entite.erreurs.add(new ImportErreurEntity(e.numLigne(), e.champ(), tronquer(e.message()))));
        em.persist(entite);
    }

    @Override
    public Optional<RapportImport> trouver(UUID id) {
        return jpa.findById(id).map(i -> new RapportImport(i.id, i.etablissementId, i.fichier, i.nbLignes,
                i.erreurs.stream().map(e -> new ErreurLigne(e.numLigne, e.champ, e.message)).toList(),
                StatutImport.valueOf(i.statut), i.creeLe));
    }

    /** La colonne message fait 300 caractères. */
    static String tronquer(String message) {
        return message.length() <= 300 ? message : message.substring(0, 297) + "...";
    }
}
