package com.cartascol.image.adapter.out.minio;

import com.cartascol.image.application.port.out.StockagePhotos;
import com.cartascol.image.domain.exception.RessourceIntrouvableException;
import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.errors.ErrorResponseException;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.InputStream;

/** Stockage des photos avec le client MinIO (fonctionne avec tout stockage S3, dont SeaweedFS). */
@Component
class StockageMinio implements StockagePhotos {

    private final MinioClient minio;
    private final ProprietesMinio proprietes;

    StockageMinio(MinioClient minio, ProprietesMinio proprietes) {
        this.minio = minio;
        this.proprietes = proprietes;
    }

    /** Crée les deux buckets s'ils n'existent pas (appelé au démarrage). */
    void creerLesBuckets() {
        for (String bucket : new String[]{proprietes.bucketBrutes(), proprietes.bucketTraitees()}) {
            try {
                if (!minio.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
                    minio.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
                }
            } catch (Exception e) {
                throw new StockageIndisponibleException("impossible de créer le bucket " + bucket, e);
            }
        }
    }

    @Override
    public void deposerBrute(String cle, byte[] contenu, String typeMime) {
        deposer(proprietes.bucketBrutes(), cle, contenu, typeMime);
    }

    @Override
    public byte[] lireBrute(String cle) {
        return lire(proprietes.bucketBrutes(), cle);
    }

    @Override
    public void deposerTraitee(String cle, byte[] png) {
        deposer(proprietes.bucketTraitees(), cle, png, "image/png");
    }

    @Override
    public byte[] lireTraitee(String cle) {
        return lire(proprietes.bucketTraitees(), cle);
    }

    private void deposer(String bucket, String cle, byte[] contenu, String typeMime) {
        try {
            minio.putObject(PutObjectArgs.builder().bucket(bucket).object(cle)
                    .stream(new ByteArrayInputStream(contenu), contenu.length, -1)
                    .contentType(typeMime).build());
        } catch (Exception e) {
            throw new StockageIndisponibleException("dépôt impossible : " + bucket + "/" + cle, e);
        }
    }

    private byte[] lire(String bucket, String cle) {
        try (InputStream flux = minio.getObject(GetObjectArgs.builder().bucket(bucket).object(cle).build())) {
            return flux.readAllBytes();
        } catch (ErrorResponseException e) {
            if ("NoSuchKey".equals(e.errorResponse().code())) {
                throw new RessourceIntrouvableException("fichier absent du stockage : " + cle);
            }
            throw new StockageIndisponibleException("lecture impossible : " + bucket + "/" + cle, e);
        } catch (Exception e) {
            throw new StockageIndisponibleException("lecture impossible : " + bucket + "/" + cle, e);
        }
    }
}
