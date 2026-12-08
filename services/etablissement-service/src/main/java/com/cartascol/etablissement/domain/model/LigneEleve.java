package com.cartascol.etablissement.domain.model;

public record LigneEleve(int numLigne, String matricule, String nom, String prenom,
                         String dateNaissance, String sexe, String classe, String niveau) {
}

