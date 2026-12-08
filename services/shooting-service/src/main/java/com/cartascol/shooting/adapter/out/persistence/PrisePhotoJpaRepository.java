package com.cartascol.shooting.adapter.out.persistence;

import com.cartascol.shooting.domain.model.StatutPhoto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

interface PrisePhotoJpaRepository extends JpaRepository<PrisePhotoEntity, UUID> {

    Optional<PrisePhotoEntity> findByEleveId(UUID eleveId);

    @Query("select p.eleveId from PrisePhotoEntity p where p.eleveId in :eleveIds")
    Set<UUID> elevesParmi(@Param("eleveIds") Collection<UUID> eleveIds);

    List<PrisePhotoEntity> findByClasseIdOrderByNomEleveAsc(UUID classeId);

    List<PrisePhotoEntity> findByStatutOrderByModifieLeAsc(StatutPhoto statut);

    List<PrisePhotoEntity> findByStatutAndClasseIdOrderByModifieLeAsc(StatutPhoto statut, UUID classeId);

    @Query("select p.statut, count(p) from PrisePhotoEntity p where p.classeId = :classeId group by p.statut")
    List<Object[]> compterParStatut(@Param("classeId") UUID classeId);
}
