package com.cartascol.etablissement.adapter.in;

import com.cartascol.etablissement.domain.model.Classe;
import com.cartascol.etablissement.domain.model.Eleve;
import com.cartascol.etablissement.domain.model.ErreurLigne;
import com.cartascol.etablissement.domain.model.Etablissement;
import com.cartascol.etablissement.domain.model.PageEleves;
import com.cartascol.etablissement.domain.model.RapportImport;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Objets échangés en JSON avec le front et le mobile (voir le contrat dans le document d'architecture). */
final class Dtos {

    private Dtos() {
    }

    record CreerEtablissementRequete(@NotBlank String nom, @NotBlank String codeUai, String adresse) {
    }

    record EtablissementReponse(UUID id, String nom, String codeUai, String adresse) {
        static EtablissementReponse de(Etablissement e) {
            return new EtablissementReponse(e.getId(), e.getNom(), e.getCodeUai(), e.getAdresse());
        }
    }

    record ClasseReponse(UUID id, String libelle, String niveau, String anneeScolaire) {
        static ClasseReponse de(Classe c) {
            return new ClasseReponse(c.getId(), c.getLibelle(), c.getNiveau(), c.getAnneeScolaire());
        }
    }

    record EleveReponse(UUID id, UUID classeId, String matricule, String nom, String prenom, LocalDate dateNaissance,
                        String sexe) {
        static EleveReponse de(Eleve e) {
            return new EleveReponse(e.getId(), e.getClasseId(), e.getMatricule(), e.getNom(), e.getPrenom(),
                    e.getDateNaissance(), e.getSexe());
        }
    }

    record PageReponse<T>(List<T> contenu, int page, int taille, long total) {
        static PageReponse<EleveReponse> de(PageEleves p) {
            return new PageReponse<>(p.contenu().stream().map(EleveReponse::de).toList(), p.page(), p.taille(), p.total());
        }
    }

    record RapportImportReponse(UUID id, UUID etablissementId, String fichier, String statut, int nbLignes,
                                int nbImportes, int nbErreurs, List<ErreurLigne> erreurs, Instant creeLe) {
        static RapportImportReponse de(RapportImport r) {
            return new RapportImportReponse(r.id(), r.etablissementId(), r.fichier(), r.statut().name(), r.nbLignes(),
                    r.nbImportes(), r.erreurs().size(), r.erreurs(), r.creeLe());
        }
    }
}
