package com.cartascol.etablissement.adapter.out.persistence;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;

interface EleveJpaRepository extends JpaRepository<EleveEntity, UUID> {

    @Query("select e.matricule from EleveEntity e where e.matricule in :matricules")
    Set<String> matriculesParmi(@Param("matricules") Collection<String> matricules);

    Page<EleveEntity> findByClasseId(UUID classeId, Pageable pageable);
}
