package com.cartascol.etablissement.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface EtablissementJpaRepository extends JpaRepository<EtablissementEntity, UUID> {

    boolean existsByCodeUai(String codeUai);
}
