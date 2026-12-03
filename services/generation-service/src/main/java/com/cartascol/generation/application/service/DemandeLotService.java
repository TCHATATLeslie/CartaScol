package com.cartascol.generation.application.service;

import com.cartascol.generation.application.port.in.DemanderLotUseCase;
import com.cartascol.generation.application.port.out.ElevesPretsRepository;
import com.cartascol.generation.application.port.out.FileGeneration;
import com.cartascol.generation.application.port.out.LotRepository;
import com.cartascol.generation.domain.model.Carte;
import com.cartascol.generation.domain.model.EleveAvecPhoto;
import com.cartascol.generation.domain.model.FormatLot;
import com.cartascol.generation.domain.model.Lot;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class DemandeLotService implements DemanderLotUseCase {

    private final ElevesPretsRepository eleves;
    private final LotRepository lots;
    private final FileGeneration file;
    private final Clock horloge;

    public DemandeLotService(ElevesPretsRepository eleves, LotRepository lots, FileGeneration file, Clock horloge) {
        this.eleves = eleves;
        this.lots = lots;
        this.file = file;
        this.horloge = horloge;
    }

    @Override
    public Lot demander(UUID etablissementId, String nomEtablissement, Set<UUID> classeIds, String anneeScolaire,
                        FormatLot format, UUID demandePar) {
        Lot.verifierAnnee(anneeScolaire);
        List<EleveAvecPhoto> prets = classeIds == null || classeIds.isEmpty()
                ? List.of() : eleves.prets(etablissementId, classeIds);
        Lot lot = Lot.demander(etablissementId, nomEtablissement, classeIds, format, prets.size(), demandePar,
                horloge.instant());
        List<Carte> cartes = prets.stream().map(e -> Carte.pour(lot.getId(), e, anneeScolaire)).toList();
        lots.creer(lot, cartes);
        file.demander(lot.getId());
        return lot;
    }
}
