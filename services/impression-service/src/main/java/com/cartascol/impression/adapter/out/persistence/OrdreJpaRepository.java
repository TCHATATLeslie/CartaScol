package com.cartascol.impression.adapter.out.persistence;

import com.cartascol.impression.domain.model.StatutOrdre;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

interface OrdreJpaRepository extends JpaRepository<OrdreEntity, UUID> {

    boolean existsByLotId(UUID lotId);

    /** Filtres facultatifs : un paramètre null n'est pas pris en compte. Les plus anciens d'abord. */
    @Query("""
            select o from OrdreEntity o
            where (:statut is null or o.statut = :statut)
              and (:etab is null or o.etablissementId = :etab)
            order by o.creeLe""")
    List<OrdreEntity> lister(@Param("statut") StatutOrdre statut, @Param("etab") UUID etablissementId);
}
