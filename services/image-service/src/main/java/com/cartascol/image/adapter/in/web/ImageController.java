package com.cartascol.image.adapter.in.web;

import com.cartascol.image.application.port.in.ConsulterImagesUseCase;
import com.cartascol.image.application.port.in.RecevoirPhotoUseCase;
import com.cartascol.image.domain.model.Image;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.UUID;

@RestController
@RequestMapping("/api/image/v1")
public class ImageController {

    private final RecevoirPhotoUseCase reception;
    private final ConsulterImagesUseCase consultation;

    public ImageController(RecevoirPhotoUseCase reception, ConsulterImagesUseCase consultation) {
        this.reception = reception;
        this.consultation = consultation;
    }

    /**
     * Envoi d'une photo par l'appli Flutter (multipart). Réponse 202 : la photo est acceptée,
     * le traitement se fait ensuite en arrière-plan.
     */
    @PostMapping(value = "/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.ACCEPTED)
    @PreAuthorize("hasAnyRole('PHOTOGRAPHE', 'ADMIN')")
    public ImageReponse envoyer(@RequestPart("fichier") MultipartFile fichier,
                                @RequestParam UUID eleveId,
                                @RequestParam UUID etablissementId,
                                @RequestParam(required = false) UUID seanceId) throws IOException {
        return ImageReponse.de(reception.recevoir(eleveId, etablissementId, seanceId, fichier.getBytes()));
    }

    @GetMapping("/images/{id}")
    @PreAuthorize("isAuthenticated()")
    public ImageReponse image(@PathVariable UUID id) {
        return ImageReponse.de(consultation.trouver(id));
    }

    /** La photo normalisée, affichée à l'opérateur pour validation et utilisée pour la carte. */
    @GetMapping(value = "/images/{id}/traitee", produces = MediaType.IMAGE_PNG_VALUE)
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<byte[]> traitee(@PathVariable UUID id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noCache()).contentType(MediaType.IMAGE_PNG)
                .body(consultation.photoTraitee(id));
    }

    @GetMapping("/images/{id}/brute")
    @PreAuthorize("hasAnyRole('OPERATEUR', 'ADMIN')")
    public ResponseEntity<byte[]> brute(@PathVariable UUID id) {
        Image image = consultation.trouver(id);
        MediaType type = image.getCleBrute().endsWith(".png") ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG;
        return ResponseEntity.ok().contentType(type).body(consultation.photoBrute(id));
    }
}
