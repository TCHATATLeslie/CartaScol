package com.cartascol.image.adapter.out.minio;

import com.cartascol.image.domain.exception.RessourceIntrouvableException;
import com.cartascol.image.support.SeaweedFsContainer;
import io.minio.MinioClient;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Vérifie le stockage sur un vrai serveur S3 (SeaweedFS, comme dans docker-compose). */
@Testcontainers(disabledWithoutDocker = true)
class StockageMinioTest {

    @Container
    static final SeaweedFsContainer S3 = new SeaweedFsContainer();

    private static StockageMinio stockage;

    @BeforeAll
    static void preparer() {
        var proprietes = new ProprietesMinio(S3.url(), SeaweedFsContainer.UTILISATEUR, SeaweedFsContainer.MOT_DE_PASSE,
                "photos-brutes", "photos-traitees");
        MinioClient client = new MinioConfig().minioClient(proprietes);
        stockage = new StockageMinio(client, proprietes);
        stockage.creerLesBuckets();
        stockage.creerLesBuckets(); // une seconde fois : les buckets existent déjà, pas d'erreur
    }

    @Test
    void deposeEtRelitUnePhotoBrute() {
        stockage.deposerBrute("etab/eleve/1.jpg", new byte[]{1, 2, 3}, "image/jpeg");

        assertThat(stockage.lireBrute("etab/eleve/1.jpg")).containsExactly(1, 2, 3);
    }

    @Test
    void lesPhotosTraiteesSontDansUnAutreBucket() {
        stockage.deposerTraitee("etab/eleve/2.png", new byte[]{9});

        assertThat(stockage.lireTraitee("etab/eleve/2.png")).containsExactly(9);
        assertThatThrownBy(() -> stockage.lireBrute("etab/eleve/2.png"))
                .isInstanceOf(RessourceIntrouvableException.class);
    }

    @Test
    void stockageInjoignable() {
        var proprietes = new ProprietesMinio("http://localhost:1", "a", "b", "x", "y");
        var injoignable = new StockageMinio(new MinioConfig().minioClient(proprietes), proprietes);

        assertThatThrownBy(() -> injoignable.lireBrute("k")).isInstanceOf(StockageIndisponibleException.class);
        assertThatThrownBy(() -> injoignable.deposerBrute("k", new byte[]{1}, "image/png"))
                .isInstanceOf(StockageIndisponibleException.class);
        assertThatThrownBy(injoignable::creerLesBuckets).isInstanceOf(StockageIndisponibleException.class);
    }
}
