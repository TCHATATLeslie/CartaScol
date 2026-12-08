package com.cartascol.etablissement.domain.model;

import com.cartascol.etablissement.domain.exception.ClasseInvalideException;

import java.time.LocalDate;
import java.util.UUID;
import java.util.regex.Pattern;

/** Une classe d'un établissement pour une année scolaire (ex. « 6e A », 2026-2027). */
public final class Classe {

    private static final Pattern ANNEE = Pattern.compile("^(\\d{4})-(\\d{4})$");

    private final UUID id;
    private final UUID etablissementId;
    private final String libelle;
    private final String niveau;
    private final String anneeScolaire;

    private Classe(UUID id, UUID etablissementId, String libelle, String niveau, String anneeScolaire) {
        this.id = id;
        this.etablissementId = etablissementId;
        this.libelle = libelle;
        this.niveau = niveau;
        this.anneeScolaire = anneeScolaire;
    }

    /** Crée une classe. Si le niveau est vide, on reprend le libellé. */
    public static Classe creer(UUID etablissementId, String libelle, String niveau, String anneeScolaire) {
        if (etablissementId == null) {
            throw new ClasseInvalideException("etablissement", "établissement obligatoire");
        }
        if (libelle == null || libelle.isBlank()) {
            throw new ClasseInvalideException("classe", "classe obligatoire");
        }
        String l = libelle.trim();
        if (l.length() > 50) {
            throw new ClasseInvalideException("classe", "classe trop longue (50 caractères maximum)");
        }
        String n = (niveau == null || niveau.isBlank()) ? l : niveau.trim();
        verifierAnnee(anneeScolaire);
        return new Classe(UUID.randomUUID(), etablissementId, l, n, anneeScolaire);
    }

    public static Classe reconstituer(UUID id, UUID etablissementId, String libelle, String niveau,
                                      String anneeScolaire) {
        return new Classe(id, etablissementId, libelle, niveau, anneeScolaire);
    }

    /** Année scolaire d'une date : à partir de septembre on passe à l'année suivante. 2026-11-30 donne « 2026-2027 ». */
    public static String anneeScolaireDe(LocalDate date) {
        int debut = date.getMonthValue() >= 9 ? date.getYear() : date.getYear() - 1;
        return debut + "-" + (debut + 1);
    }

    /** Clé de comparaison des libellés : « 6e a » et « 6E A » désignent la même classe. */
    public static String cle(String libelle) {
        return libelle == null ? "" : libelle.trim().replaceAll("\\s+", " ").toUpperCase();
    }

    private static void verifierAnnee(String annee) {
        var m = annee == null ? null : ANNEE.matcher(annee);
        if (m == null || !m.matches() || Integer.parseInt(m.group(2)) != Integer.parseInt(m.group(1)) + 1) {
            throw new ClasseInvalideException("anneeScolaire", "année scolaire invalide, format attendu : 2026-2027");
        }
    }

    public UUID getId() { return id; }
    public UUID getEtablissementId() { return etablissementId; }
    public String getLibelle() { return libelle; }
    public String getNiveau() { return niveau; }
    public String getAnneeScolaire() { return anneeScolaire; }
}
