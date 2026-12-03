package com.cartascol.generation.application.service;

import com.cartascol.generation.application.port.in.ConsulterLotsUseCase;
import com.cartascol.generation.application.port.out.LotRepository;
import com.cartascol.generation.application.port.out.StockageCartes;
import com.cartascol.generation.domain.exception.RessourceIntrouvableException;
import com.cartascol.generation.domain.model.Lot;
import com.cartascol.generation.domain.model.StatutLot;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.util.List;
import java.util.UUID;

@Service
public class ConsultationLotsService implements ConsulterLotsUseCase {

    private final LotRepository lots;
    private final StockageCartes stockage;

    public ConsultationLotsService(LotRepository lots, StockageCartes stockage) {
        this.lots = lots;
        this.stockage = stockage;
    }

    @Override
    public Lot trouver(UUID lotId) {
        return lots.trouver(lotId).orElseThrow(() -> new RessourceIntrouvableException("lot introuvable : " + lotId));
    }

    @Override
    public List<Lot> deLEtablissement(UUID etablissementId) {
        return lots.deLEtablissement(etablissementId);
    }

    @Override
    public InputStream fichier(UUID lotId) {
        Lot lot = trouver(lotId);
        if (lot.getStatut() != StatutLot.GENERE) {
            throw new RessourceIntrouvableException("le lot n'est pas encore généré (" + lot.getStatut() + ")");
        }
        return stockage.lire(lot.getCleFichier());
    }
}
