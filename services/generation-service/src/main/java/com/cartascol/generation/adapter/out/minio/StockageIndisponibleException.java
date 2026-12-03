package com.cartascol.generation.adapter.out.minio;

/** Le stockage S3 ne répond pas : erreur technique, la génération sera réessayée. */
public class StockageIndisponibleException extends RuntimeException {

    public StockageIndisponibleException(String message, Throwable cause) {
        super(message, cause);
    }
}
