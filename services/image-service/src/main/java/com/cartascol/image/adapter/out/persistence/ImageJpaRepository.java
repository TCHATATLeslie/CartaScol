package com.cartascol.image.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface ImageJpaRepository extends JpaRepository<ImageEntity, UUID> {
}
