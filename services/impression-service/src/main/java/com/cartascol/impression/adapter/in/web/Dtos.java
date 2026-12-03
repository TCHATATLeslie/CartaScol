package com.cartascol.impression.adapter.in.web;

import com.cartascol.impression.domain.model.ChangementStatut;
import com.cartascol.impression.domain.model.OrdreImpression;
import com.cartascol.impression.domain.model.StatutOrdre;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Objets échangés en JSON par les routes REST. */
final class Dtos {

    private Dtos() {
    }

    record ChangementRequete(@NotNull StatutOrdre statut, String commentaire) {
    }

    /** lotId sert à télécharger le fichier : GET /api/generation/v1/lots/{lotId}/fichier */
    record OrdreReponse(UUID id, UUID lotId, UUID etablissementId, int nbCartes, StatutOrdre statut,
                        Set<StatutOrdre> statutsPossibles, UUID imprimeurId, String commentaire, Instant creeLe,
                        Instant modifieLe) {
        static OrdreReponse de(OrdreImpression o) {
            return new OrdreReponse(o.getId(), o.getLotId(), o.getEtablissementId(), o.getNbCartes(), o.getStatut(),
                    o.getStatut().suivants(), o.getImprimeurId(), o.getCommentaire(), o.getCreeLe(), o.getModifieLe());
        }
    }

    record LigneHistorique(StatutOrdre ancien, StatutOrdre nouveau, UUID auteur, Instant date, String commentaire) {
        static LigneHistorique de(ChangementStatut c) {
            return new LigneHistorique(c.ancien(), c.nouveau(), c.auteur(), c.date(), c.commentaire());
        }
    }

    record OrdreDetailReponse(OrdreReponse ordre, List<LigneHistorique> historique) {
    }
}
