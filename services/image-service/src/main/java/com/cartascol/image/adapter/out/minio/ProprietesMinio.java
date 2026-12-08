package com.cartascol.image.adapter.out.minio;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Section « minio » de config-repo/image-service.yml. */
@ConfigurationProperties(prefix = "minio")
public record ProprietesMinio(String url, String accessKey, String secretKey, String bucketBrutes,
                              String bucketTraitees) {
}
