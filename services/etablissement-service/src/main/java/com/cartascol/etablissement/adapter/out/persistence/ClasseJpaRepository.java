package com.cartascol.etablissement.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

interface ClasseJpaRepository extends JpaRepository<ClasseEntity, UUID> {

    List<ClasseEntity> findByEtablissementIdOrderByLibelle(UUID etablissementId);

    List<ClasseEntity> findByEtablissementIdAndAnneeScolaire(UUID etablissementId, String anneeScolaire);
}
