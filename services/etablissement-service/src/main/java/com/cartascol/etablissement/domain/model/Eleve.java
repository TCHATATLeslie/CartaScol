package com.cartascol.etablissement.domain.model;

import com.cartascol.etablissement.domain.exception.EleveInvalideException;

import java.time.LocalDate;
import java.util.UUID;

/** Un élève inscrit dans une classe. Les règles de validité sont vérifiées à la création. */
public final class Eleve {

    private static final int MATRICULE_MAX = 30;
    private static final int NOM_MAX = 100;

    private final UUID id;
    private final UUID classeId;
    private final String matricule;
    private final String nom;
    private final String prenom;
    private final LocalDate dateNaissance;
    private final String sexe;

    private Eleve(UUID id, UUID classeId, String matricule, String nom, String prenom,
                  LocalDate dateNaissance, String sexe) {
        this.id = id;
        this.classeId = classeId;
        this.matricule = matricule;
        this.nom = nom;
        this.prenom = prenom;
        this.dateNaissance = dateNaissance;
        this.sexe = sexe;
    }

    /** Crée un nouvel élève après avoir vérifié toutes les règles. */
    public static Eleve creer(String matricule, String nom, String prenom, LocalDate dateNaissance,
                              String sexe, UUID classeId) {
        String m = texteObligatoire(matricule, "matricule", MATRICULE_MAX);
        String n = texteObligatoire(nom, "nom", NOM_MAX);
        String p = texteObligatoire(prenom, "prenom", NOM_MAX);
        if (dateNaissance == null) {
            throw new EleveInvalideException("dateNaissance", "date de naissance obligatoire");
        }
        if (!dateNaissance.isBefore(LocalDate.now())) {
            throw new EleveInvalideException("dateNaissance", "la date de naissance doit être dans le passé");
        }
        String s = sexe == null ? "" : sexe.trim().toUpperCase();
        if (!s.equals("M") && !s.equals("F")) {
            throw new EleveInvalideException("sexe", "sexe doit valoir M ou F");
        }
        if (classeId == null) {
            throw new EleveInvalideException("classe", "classe obligatoire");
        }
        return new Eleve(UUID.randomUUID(), classeId, m, n, p, dateNaissance, s);
    }

    /** Recharge un élève déjà enregistré (depuis la base), sans revalider. */
    public static Eleve reconstituer(UUID id, UUID classeId, String matricule, String nom, String prenom,
                                     LocalDate dateNaissance, String sexe) {
        return new Eleve(id, classeId, matricule, nom, prenom, dateNaissance, sexe);
    }

    private static String texteObligatoire(String valeur, String champ, int max) {
        if (valeur == null || valeur.isBlank()) {
            throw new EleveInvalideException(champ, champ + " obligatoire");
        }
        String v = valeur.trim();
        if (v.length() > max) {
            throw new EleveInvalideException(champ, champ + " trop long (" + max + " caractères maximum)");
        }
        return v;
    }

    public UUID getId() { return id; }
    public UUID getClasseId() { return classeId; }
    public String getMatricule() { return matricule; }
    public String getNom() { return nom; }
    public String getPrenom() { return prenom; }
    public LocalDate getDateNaissance() { return dateNaissance; }
    public String getSexe() { return sexe; }
}
