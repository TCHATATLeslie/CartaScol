package com.cartascol.generation.domain.model;

import java.util.Objects;

/**
 * Tout ce qui est imprimé sur une carte. Construit avec un Builder (patron de conception Builder) :
 * les champs sont nommés à l'appel et la validation est faite une seule fois, dans build().
 */
public record DonneesCarte(String nomEtablissement, String nomComplet, String matricule, String anneeScolaire,
                           byte[] photo) {

    public static Builder builder() {
        return new Builder();
    }

    public static DonneesCarte depuis(Carte carte, String nomEtablissement, byte[] photo) {
        return builder()
                .etablissement(nomEtablissement)
                .eleve(carte.getNomComplet())
                .matricule(carte.getMatricule())
                .anneeScolaire(carte.getAnneeScolaire())
                .photo(photo)
                .build();
    }

    public static final class Builder {

        private String nomEtablissement;
        private String nomComplet;
        private String matricule;
        private String anneeScolaire;
        private byte[] photo;

        private Builder() {
        }

        public Builder etablissement(String nom) {
            this.nomEtablissement = nom;
            return this;
        }

        public Builder eleve(String nomComplet) {
            this.nomComplet = nomComplet;
            return this;
        }

        public Builder matricule(String matricule) {
            this.matricule = matricule;
            return this;
        }

        public Builder anneeScolaire(String annee) {
            this.anneeScolaire = annee;
            return this;
        }

        public Builder photo(byte[] photo) {
            this.photo = photo;
            return this;
        }

        public DonneesCarte build() {
            Objects.requireNonNull(nomEtablissement, "nom de l'établissement obligatoire");
            Objects.requireNonNull(nomComplet, "nom de l'élève obligatoire");
            Objects.requireNonNull(matricule, "matricule obligatoire");
            Objects.requireNonNull(anneeScolaire, "année scolaire obligatoire");
            if (photo == null || photo.length == 0) {
                throw new IllegalStateException("photo obligatoire");
            }
            return new DonneesCarte(nomEtablissement, nomComplet, matricule, anneeScolaire, photo);
        }
    }
}
