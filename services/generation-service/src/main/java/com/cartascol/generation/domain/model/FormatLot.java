package com.cartascol.generation.domain.model;

/** Format du fichier livré à l'imprimeur. */
public enum FormatLot {
    /** Un seul PDF, une carte par page au format carte bancaire (85,6 x 54 mm). */
    PDF("pdf", "application/pdf"),
    /** Une archive ZIP contenant une image PNG par carte. */
    PNG("zip", "application/zip");

    private final String extension;
    private final String typeMime;

    FormatLot(String extension, String typeMime) {
        this.extension = extension;
        this.typeMime = typeMime;
    }

    public String extension() {
        return extension;
    }

    public String typeMime() {
        return typeMime;
    }
}
