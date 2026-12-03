package com.cartascol.impression.application.service;

import com.cartascol.events.LotGenere;
import com.cartascol.events.Topics;
import com.cartascol.impression.application.port.in.ChangerStatutUseCase;
import com.cartascol.impression.application.port.in.ConsulterOrdresUseCase;
import com.cartascol.impression.application.port.in.RecevoirLotGenereUseCase;
import com.cartascol.impression.application.port.out.EvenementsTraites;
import com.cartascol.impression.application.port.out.OrdreRepository;
import com.cartascol.impression.domain.exception.RessourceIntrouvableException;
import com.cartascol.impression.domain.model.ChangementStatut;
import com.cartascol.impression.domain.model.OrdreImpression;
import com.cartascol.impression.domain.model.StatutOrdre;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

@Service
public class ImpressionService implements RecevoirLotGenereUseCase, ChangerStatutUseCase, ConsulterOrdresUseCase {

    private final OrdreRepository ordres;
    private final EvenementsTraites traites;
    private final Clock horloge;

    public ImpressionService(OrdreRepository ordres, EvenementsTraites traites, Clock horloge) {
        this.ordres = ordres;
        this.traites = traites;
        this.horloge = horloge;
    }

    @Override
    @Transactional
    public void lotGenere(UUID eventId, LotGenere payload) {
        if (traites.dejaTraite(eventId)) {
            return;
        }
        if (!ordres.existePourLot(payload.lotId())) {
            OrdreImpression ordre = OrdreImpression.pourLot(payload.lotId(), payload.etablissementId(),
                    payload.nbCartes(), payload.cleFichier(), horloge.instant());
            ordres.creer(ordre, ordre.creation());
        }
        traites.marquer(eventId, Topics.LOT_GENERE);
    }

    @Override
    @Transactional
    public OrdreImpression changer(UUID ordreId, StatutOrdre nouveau, UUID auteur, String commentaire) {
        OrdreImpression ordre = charger(ordreId);
        ChangementStatut changement = ordre.changerStatut(nouveau, auteur, commentaire, horloge.instant());
        ordres.enregistrer(ordre, changement);
        return ordre;
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrdreImpression> lister(StatutOrdre statut, UUID etablissementId) {
        return ordres.lister(statut, etablissementId);
    }

    @Override
    @Transactional(readOnly = true)
    public OrdreAvecHistorique trouver(UUID ordreId) {
        return new OrdreAvecHistorique(charger(ordreId), ordres.historique(ordreId));
    }

    private OrdreImpression charger(UUID ordreId) {
        return ordres.trouver(ordreId)
                .orElseThrow(() -> new RessourceIntrouvableException("ordre d'impression introuvable : " + ordreId));
    }
}
