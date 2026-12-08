package com.cartascol.generation.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

interface LotJpaRepository extends JpaRepository<LotEntity, UUID> {

    List<LotEntity> findByEtablissementIdOrderByCreeLeDesc(UUID etablissementId);
}
