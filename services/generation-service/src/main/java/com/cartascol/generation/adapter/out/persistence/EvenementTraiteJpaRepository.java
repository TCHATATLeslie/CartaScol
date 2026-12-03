package com.cartascol.generation.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface EvenementTraiteJpaRepository extends JpaRepository<EvenementTraiteEntity, UUID> {
}
