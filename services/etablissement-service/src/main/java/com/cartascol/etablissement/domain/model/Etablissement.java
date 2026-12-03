package com.cartascol.etablissement.domain.model;

import com.cartascol.etablissement.domain.exception.EtablissementInvalideException;

import java.util.UUID;

/** Un établissement scolaire, identifié par son code UAI. */
public final class Etablissement {

    private final UUID id;
    private final String nom;
    private final String codeUai;
    private final String adresse;

    private Etablissement(UUID id, String nom, String codeUai, String adresse) {
        this.id = id;
        this.nom = nom;
        this.codeUai = codeUai;
        this.adresse = adresse;
    }

    public static Etablissement creer(String nom, String codeUai, String adresse) {
        if (nom == null || nom.isBlank()) {
            throw new EtablissementInvalideException("nom", "nom obligatoire");
        }
        if (codeUai == null || codeUai.isBlank()) {
            throw new EtablissementInvalideException("codeUai", "code UAI obligatoire");
        }
        String code = codeUai.trim().toUpperCase();
        if (code.length() > 20) {
            throw new EtablissementInvalideException("codeUai", "code UAI trop long (20 caractères maximum)");
        }
        String a = (adresse == null || adresse.isBlank()) ? null : adresse.trim();
        return new Etablissement(UUID.randomUUID(), nom.trim(), code, a);
    }

    public static Etablissement reconstituer(UUID id, String nom, String codeUai, String adresse) {
        return new Etablissement(id, nom, codeUai, adresse);
    }

    public UUID getId() { return id; }
    public String getNom() { return nom; }
    public String getCodeUai() { return codeUai; }
    public String getAdresse() { return adresse; }
}
