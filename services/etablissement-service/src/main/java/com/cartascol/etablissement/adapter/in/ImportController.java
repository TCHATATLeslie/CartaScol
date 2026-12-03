package com.cartascol.etablissement.adapter.in;

import com.cartascol.etablissement.adapter.in.Dtos.RapportImportReponse;
import com.cartascol.etablissement.application.port.in.ImporterElevesUseCase;
import com.cartascol.etablissement.domain.exception.FichierIllisibleException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;

@RestController
@RequestMapping("/api/etablissement/v1")
public class ImportController {

    private final ImporterElevesUseCase importer;

    public ImportController(ImporterElevesUseCase importer) {
        this.importer = importer;
    }

    /** Le front envoie le fichier dans un champ multipart nommé « fichier ». */
    @PostMapping(path = "/etablissements/{id}/imports", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'GESTIONNAIRE')")
    public RapportImportReponse importer(@PathVariable UUID id, @RequestParam("fichier") MultipartFile fichier) {
        if (fichier.isEmpty()) {
            throw new FichierIllisibleException("fichier vide");
        }
        try (InputStream contenu = fichier.getInputStream()) {
            return RapportImportReponse.de(importer.importer(id, fichier.getOriginalFilename(), contenu));
        } catch (IOException e) {
            throw new FichierIllisibleException("fichier illisible", e);
        }
    }

    @GetMapping("/imports/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'GESTIONNAIRE')")
    public RapportImportReponse rapport(@PathVariable UUID id) {
        return RapportImportReponse.de(importer.rapport(id));
    }
}
