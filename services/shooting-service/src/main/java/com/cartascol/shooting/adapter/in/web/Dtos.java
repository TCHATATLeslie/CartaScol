package com.cartascol.shooting.adapter.in.web;

import com.cartascol.shooting.domain.model.Avancement;
import com.cartascol.shooting.domain.model.PrisePhoto;
import com.cartascol.shooting.domain.model.Seance;
import com.cartascol.shooting.domain.model.StatutPhoto;
import com.cartascol.shooting.domain.model.StatutSeance;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

/** Objets échangés en JSON par les routes REST (séparés du domaine). */
final class Dtos {

    private Dtos() {
    }

    record PlanifierSeanceRequete(@NotNull UUID etablissementId, @NotNull UUID classeId,
                                  @NotNull UUID photographeId, @NotNull LocalDate datePrevue) {
    }

    enum Decision { VALIDER, REJETER }

    record ValidationRequete(@NotNull Decision decision, String motif) {
    }

    record SeanceReponse(UUID id, UUID etablissementId, UUID classeId, UUID photographeId, LocalDate datePrevue,
                         StatutSeance statut) {
        static SeanceReponse de(Seance s) {
            return new SeanceReponse(s.getId(), s.getEtablissementId(), s.getClasseId(), s.getPhotographeId(),
                    s.getDatePrevue(), s.getStatut());
        }
    }

    record PriseReponse(UUID id, UUID eleveId, UUID classeId, String nomEleve, UUID imageId, StatutPhoto statut,
                        String motifRejet, UUID validePar, Instant valideLe) {
        static PriseReponse de(PrisePhoto p) {
            return new PriseReponse(p.getId(), p.getEleveId(), p.getClasseId(), p.getNomEleve(), p.getImageId(),
                    p.getStatut(), p.getMotifRejet(), p.getValidePar(), p.getValideLe());
        }
    }

    record AvancementReponse(UUID classeId, Map<StatutPhoto, Long> parStatut, long total, int pourcentageValide) {
        static AvancementReponse de(Avancement a) {
            return new AvancementReponse(a.classeId(), a.parStatut(), a.total(), a.pourcentageValide());
        }
    }
}
