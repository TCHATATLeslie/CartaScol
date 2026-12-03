package com.cartascol.shooting.adapter.out.persistence;

import com.cartascol.shooting.application.port.out.PrisePhotoRepository;
import com.cartascol.shooting.domain.model.PrisePhoto;
import com.cartascol.shooting.domain.model.StatutPhoto;
import jakarta.persistence.EntityManager;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Component
class PrisePhotoAdapter implements PrisePhotoRepository {

    /** Les élèves sont cherchés par paquets pour ne pas envoyer une requête IN géante. */
    static final int TAILLE_LOT_IN = 1000;

    private final EntityManager em;
    private final PrisePhotoJpaRepository jpa;

    PrisePhotoAdapter(EntityManager em, PrisePhotoJpaRepository jpa) {
        this.em = em;
        this.jpa = jpa;
    }

    @Override
    public void enregistrer(PrisePhoto prise) {
        PrisePhotoEntity existante = em.find(PrisePhotoEntity.class, prise.getId());
        if (existante == null) {
            em.persist(new PrisePhotoEntity(prise));
        } else {
            if (existante.version != prise.getVersion()) {
                // Quelqu'un a modifié la prise entre la lecture et l'enregistrement
                throw new ObjectOptimisticLockingFailureException(PrisePhotoEntity.class, prise.getId());
            }
            existante.copier(prise);
        }
        em.flush();
    }

    @Override
    public void enregistrerNouvelles(List<PrisePhoto> prises) {
        prises.forEach(p -> em.persist(new PrisePhotoEntity(p)));
        em.flush();
    }

    @Override
    public Optional<PrisePhoto> trouver(UUID id) {
        return jpa.findById(id).map(PrisePhotoEntity::versDomaine);
    }

    @Override
    public Optional<PrisePhoto> parEleve(UUID eleveId) {
        return jpa.findByEleveId(eleveId).map(PrisePhotoEntity::versDomaine);
    }

    @Override
    public Set<UUID> elevesDejaConnus(Collection<UUID> eleveIds) {
        Set<UUID> connus = new HashSet<>();
        List<UUID> liste = new ArrayList<>(eleveIds);
        for (int i = 0; i < liste.size(); i += TAILLE_LOT_IN) {
            connus.addAll(jpa.elevesParmi(liste.subList(i, Math.min(i + TAILLE_LOT_IN, liste.size()))));
        }
        return connus;
    }

    @Override
    public List<PrisePhoto> deLaClasse(UUID classeId) {
        return jpa.findByClasseIdOrderByNomEleveAsc(classeId).stream().map(PrisePhotoEntity::versDomaine).toList();
    }

    @Override
    public List<PrisePhoto> parStatut(StatutPhoto statut, UUID classeId) {
        var entites = classeId == null
                ? jpa.findByStatutOrderByModifieLeAsc(statut)
                : jpa.findByStatutAndClasseIdOrderByModifieLeAsc(statut, classeId);
        return entites.stream().map(PrisePhotoEntity::versDomaine).toList();
    }

    @Override
    public Map<StatutPhoto, Long> compterParStatut(UUID classeId) {
        Map<StatutPhoto, Long> compte = new EnumMap<>(StatutPhoto.class);
        for (Object[] ligne : jpa.compterParStatut(classeId)) {
            compte.put((StatutPhoto) ligne[0], (Long) ligne[1]);
        }
        return compte;
    }
}
