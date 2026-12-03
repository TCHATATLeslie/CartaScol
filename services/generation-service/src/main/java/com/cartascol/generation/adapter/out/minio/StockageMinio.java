package com.cartascol.generation.adapter.out.minio;

import com.cartascol.generation.application.port.out.SourcePhotos;
import com.cartascol.generation.application.port.out.StockageCartes;
import com.cartascol.generation.domain.exception.RessourceIntrouvableException;
import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.UploadObjectArgs;
import io.minio.errors.ErrorResponseException;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.nio.file.Path;
import java.util.UUID;

/**
 * Accès au stockage S3 (SeaweedFS en local) avec le client MinIO :
 * lecture des photos validées et dépôt des fichiers de lots.
 */
@Component
class StockageMinio implements StockageCartes, SourcePhotos {

    private final MinioClient minio;
    private final ProprietesMinio proprietes;

    StockageMinio(MinioClient minio, ProprietesMinio proprietes) {
        this.minio = minio;
        this.proprietes = proprietes;
    }

    void creerLeBucketDesCartes() {
        String bucket = proprietes.bucketCartes();
        try {
            if (!minio.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
                minio.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            }
        } catch (Exception e) {
            throw new StockageIndisponibleException("impossible de créer le bucket " + bucket, e);
        }
    }

    /** Même convention de clé qu'image-service : {etablissementId}/{eleveId}/{imageId}.png */
    @Override
    public byte[] photoTraitee(UUID etablissementId, UUID eleveId, UUID imageId) {
        String cle = etablissementId + "/" + eleveId + "/" + imageId + ".png";
        try (InputStream flux = ouvrir(proprietes.bucketPhotos(), cle)) {
            return flux.readAllBytes();
        } catch (java.io.IOException e) {
            throw new StockageIndisponibleException("lecture impossible : " + cle, e);
        }
    }

    @Override
    public void deposer(String cle, Path fichier, String typeMime) {
        try {
            minio.uploadObject(UploadObjectArgs.builder().bucket(proprietes.bucketCartes()).object(cle)
                    .filename(fichier.toString()).contentType(typeMime).build());
        } catch (Exception e) {
            throw new StockageIndisponibleException("dépôt impossible : " + cle, e);
        }
    }

    @Override
    public InputStream lire(String cle) {
        return ouvrir(proprietes.bucketCartes(), cle);
    }

    private InputStream ouvrir(String bucket, String cle) {
        try {
            return minio.getObject(GetObjectArgs.builder().bucket(bucket).object(cle).build());
        } catch (ErrorResponseException e) {
            String code = e.errorResponse().code();
            if ("NoSuchKey".equals(code) || "NoSuchBucket".equals(code)) {
                throw new RessourceIntrouvableException("fichier absent du stockage : " + bucket + "/" + cle);
            }
            throw new StockageIndisponibleException("lecture impossible : " + bucket + "/" + cle, e);
        } catch (Exception e) {
            throw new StockageIndisponibleException("lecture impossible : " + bucket + "/" + cle, e);
        }
    }
}
