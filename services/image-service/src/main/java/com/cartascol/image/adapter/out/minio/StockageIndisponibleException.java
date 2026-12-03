package com.cartascol.image.adapter.out.minio;

/** Le stockage S3 ne répond pas : erreur technique, le traitement sera réessayé. */
public class StockageIndisponibleException extends RuntimeException {

    public StockageIndisponibleException(String message, Throwable cause) {
        super(message, cause);
    }
}
