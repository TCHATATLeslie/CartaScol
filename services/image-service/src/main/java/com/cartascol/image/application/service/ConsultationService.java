package com.cartascol.image.application.service;

import com.cartascol.image.application.port.in.ConsulterImagesUseCase;
import com.cartascol.image.application.port.out.ImageRepository;
import com.cartascol.image.application.port.out.StockagePhotos;
import com.cartascol.image.domain.exception.RessourceIntrouvableException;
import com.cartascol.image.domain.model.Image;
import com.cartascol.image.domain.model.StatutImage;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class ConsultationService implements ConsulterImagesUseCase {

    private final ImageRepository images;
    private final StockagePhotos stockage;

    public ConsultationService(ImageRepository images, StockagePhotos stockage) {
        this.images = images;
        this.stockage = stockage;
    }

    @Override
    public Image trouver(UUID imageId) {
        return images.trouver(imageId)
                .orElseThrow(() -> new RessourceIntrouvableException("image introuvable : " + imageId));
    }

    @Override
    public byte[] photoTraitee(UUID imageId) {
        Image image = trouver(imageId);
        if (image.getStatut() != StatutImage.TRAITE) {
            throw new RessourceIntrouvableException("la photo n'est pas encore traitée (" + image.getStatut() + ")");
        }
        return stockage.lireTraitee(image.getCleTraitee());
    }

    @Override
    public byte[] photoBrute(UUID imageId) {
        return stockage.lireBrute(trouver(imageId).getCleBrute());
    }
}
