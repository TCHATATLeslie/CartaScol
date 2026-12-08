package com.cartascol.generation.adapter.out.persistence;

import com.cartascol.generation.domain.model.StatutCarte;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

interface CarteJpaRepository extends JpaRepository<CarteEntity, UUID> {

    List<CarteEntity> findByLotIdOrderByNomCompletAscMatriculeAsc(UUID lotId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update CarteEntity c set c.statut = :statut where c.id = :id")
    void changerStatut(@Param("id") UUID id, @Param("statut") StatutCarte statut);
}
