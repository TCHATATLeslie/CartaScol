package com.cartascol.generation.application.port.out;

import java.io.InputStream;
import java.nio.file.Path;

/** Bucket « cartes » du stockage S3. */
public interface StockageCartes {

    void deposer(String cle, Path fichier, String typeMime);

    InputStream lire(String cle);
}
