package com.cartascol.generation.adapter.out.minio;

import io.minio.MinioClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(ProprietesMinio.class)
public class MinioConfig {

    private static final Logger LOG = LoggerFactory.getLogger(MinioConfig.class);

    @Bean
    MinioClient minioClient(ProprietesMinio p) {
        return MinioClient.builder().endpoint(p.url()).credentials(p.accessKey(), p.secretKey()).build();
    }

    /** Au démarrage : crée le bucket « cartes ». Si le stockage ne répond pas, le service démarre quand même. */
    @Bean
    ApplicationRunner creationDuBucket(StockageMinio stockage) {
        return args -> {
            try {
                stockage.creerLeBucketDesCartes();
            } catch (StockageIndisponibleException e) {
                LOG.warn("{} : vérifie que le conteneur minio (SeaweedFS) tourne", e.getMessage());
            }
        };
    }
}
