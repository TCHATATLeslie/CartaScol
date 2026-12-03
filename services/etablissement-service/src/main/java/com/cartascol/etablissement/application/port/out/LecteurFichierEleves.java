package com.cartascol.etablissement.application.port.out;

import com.cartascol.etablissement.domain.model.LigneEleve;

import java.io.InputStream;
import java.util.List;

/** Lit un fichier d'élèves. Une implémentation par format (CSV, Excel). */
public interface LecteurFichierEleves {

    boolean accepte(String nomFichier);

    List<LigneEleve> lire(InputStream contenu);
}
