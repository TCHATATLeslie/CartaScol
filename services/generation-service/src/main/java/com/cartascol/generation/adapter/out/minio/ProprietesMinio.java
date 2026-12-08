package com.cartascol.generation.adapter.out.minio;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Section « minio » de config-repo/generation-service.yml.
 * bucketPhotos : bucket où image-service range les photos normalisées (lecture seule ici).
 */
@ConfigurationProperties(prefix = "minio")
public record ProprietesMinio(String url, String accessKey, String secretKey, String bucketCartes,
                              String bucketPhotos) {
}
