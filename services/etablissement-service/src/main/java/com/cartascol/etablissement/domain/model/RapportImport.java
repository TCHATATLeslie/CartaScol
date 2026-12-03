package com.cartascol.etablissement.domain.model;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Rapport d'un import, renvoyé au gestionnaire et conservé en base. */
public record RapportImport(UUID id, UUID etablissementId, String fichier, int nbLignes,
                            List<ErreurLigne> erreurs, StatutImport statut, Instant creeLe) {

    public RapportImport {
        erreurs = List.copyOf(erreurs);
    }

    public static RapportImport depuis(UUID id, UUID etablissementId, String fichier, AnalyseImport analyse,
                                       Instant creeLe) {
        return new RapportImport(id, etablissementId, fichier, analyse.nbLignes(), analyse.erreurs(),
                statutDe(analyse), creeLe);
    }

    public int nbImportes() {
        return nbLignes - erreurs.size();
    }

    static StatutImport statutDe(AnalyseImport analyse) {
        if (analyse.elevesValides().isEmpty()) {
            return StatutImport.ECHEC;
        }
        return analyse.erreurs().isEmpty() ? StatutImport.TERMINE : StatutImport.TERMINE_AVEC_ERREURS;
    }
}

