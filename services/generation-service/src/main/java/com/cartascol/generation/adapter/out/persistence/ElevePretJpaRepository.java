package com.cartascol.generation.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

interface ElevePretJpaRepository extends JpaRepository<ElevePretEntity, UUID> {

    @Query("select e.eleveId from ElevePretEntity e where e.eleveId in :ids")
    Set<UUID> connusParmi(@Param("ids") Collection<UUID> ids);

    @Query("""
            select e from ElevePretEntity e
            where e.etablissementId = :etab and e.classeId in :classes and e.imageTraiteeId is not null
            order by e.nom, e.prenom, e.matricule""")
    List<ElevePretEntity> prets(@Param("etab") UUID etablissementId, @Param("classes") Collection<UUID> classeIds);
}
