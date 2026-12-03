package com.cartascol.generation.adapter.out.minio;

import com.cartascol.generation.domain.exception.RessourceIntrouvableException;
import com.cartascol.generation.support.SeaweedFsContainer;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Vérifie le stockage sur un vrai serveur S3 (SeaweedFS, comme dans docker-compose). */
@Testcontainers(disabledWithoutDocker = true)
class StockageMinioTest {

    @Container
    static final SeaweedFsContainer S3 = new SeaweedFsContainer();

    private static MinioClient client;
    private static StockageMinio stockage;

    @BeforeAll
    static void preparer() throws Exception {
        var proprietes = new ProprietesMinio(S3.url(), SeaweedFsContainer.UTILISATEUR, SeaweedFsContainer.MOT_DE_PASSE,
                "cartes", "photos-traitees");
        client = new MinioConfig().minioClient(proprietes);
        client.makeBucket(MakeBucketArgs.builder().bucket("photos-traitees").build());
        stockage = new StockageMinio(client, proprietes);
        stockage.creerLeBucketDesCartes();
        stockage.creerLeBucketDesCartes(); // déjà créé : pas d'erreur
    }

    @Test
    void litLaPhotoValideeRangeeParImageService() throws Exception {
        UUID etab = UUID.randomUUID();
        UUID eleve = UUID.randomUUID();
        UUID image = UUID.randomUUID();
        client.putObject(PutObjectArgs.builder().bucket("photos-traitees").object(etab + "/" + eleve + "/" + image + ".png")
                .stream(new ByteArrayInputStream(new byte[]{4, 2}), 2, -1).build());

        assertThat(stockage.photoTraitee(etab, eleve, image)).containsExactly(4, 2);
    }

    @Test
    void unePhotoAbsenteDonneRessourceIntrouvable() {
        assertThatThrownBy(() -> stockage.photoTraitee(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID()))
                .isInstanceOf(RessourceIntrouvableException.class);
    }

    @Test
    void deposeEtRelitLeFichierDUnLot() throws Exception {
        Path fichier = Files.createTempFile("lot", ".pdf");
        Files.write(fichier, new byte[]{1, 2, 3});

        stockage.deposer("lot-1/lot.pdf", fichier, "application/pdf");

        try (InputStream lu = stockage.lire("lot-1/lot.pdf")) {
            assertThat(lu.readAllBytes()).containsExactly(1, 2, 3);
        }
        Files.delete(fichier);
    }

    @Test
    void stockageInjoignable() {
        var proprietes = new ProprietesMinio("http://localhost:1", "a", "b", "x", "y");
        var injoignable = new StockageMinio(new MinioConfig().minioClient(proprietes), proprietes);

        assertThatThrownBy(() -> injoignable.lire("k")).isInstanceOf(StockageIndisponibleException.class);
        assertThatThrownBy(() -> injoignable.deposer("k", Path.of("/inexistant"), "application/pdf"))
                .isInstanceOf(StockageIndisponibleException.class);
        assertThatThrownBy(injoignable::creerLeBucketDesCartes).isInstanceOf(StockageIndisponibleException.class);
    }
}
