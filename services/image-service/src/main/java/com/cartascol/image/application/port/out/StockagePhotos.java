package com.cartascol.image.application.port.out;

/** Stockage des fichiers (S3 : SeaweedFS en local, compatible MinIO). */
public interface StockagePhotos {

    void deposerBrute(String cle, byte[] contenu, String typeMime);

    byte[] lireBrute(String cle);

    void deposerTraitee(String cle, byte[] png);

    byte[] lireTraitee(String cle);
}
