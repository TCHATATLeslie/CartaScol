package com.cartascol.image.adapter.out.persistence;

import com.cartascol.image.application.port.out.ImageRepository;
import com.cartascol.image.domain.model.Image;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Component
class ImageAdapter implements ImageRepository {

    private final EntityManager em;
    private final ImageJpaRepository jpa;

    ImageAdapter(EntityManager em, ImageJpaRepository jpa) {
        this.em = em;
        this.jpa = jpa;
    }

    /**
     * Chaque enregistrement est validé tout de suite (sa propre transaction) :
     * le nombre de tentatives est conservé même si le traitement plante juste après.
     */
    @Override
    @Transactional
    public void enregistrer(Image image) {
        ImageEntity existante = em.find(ImageEntity.class, image.getId());
        if (existante == null) {
            em.persist(new ImageEntity(image));
        } else {
            existante.copier(image);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Image> trouver(UUID id) {
        return jpa.findById(id).map(ImageEntity::versDomaine);
    }
}
