package com.cartascol.impression.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

interface HistoriqueJpaRepository extends JpaRepository<HistoriqueEntity, Long> {

    List<HistoriqueEntity> findByOrdreIdOrderByDateAscIdAsc(UUID ordreId);
}
