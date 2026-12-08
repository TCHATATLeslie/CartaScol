package com.cartascol.generation.application.service;

import com.cartascol.events.LotGenere;
import com.cartascol.generation.application.port.in.GenererLotUseCase;
import com.cartascol.generation.application.port.out.AssemblageLot;
import com.cartascol.generation.application.port.out.LotGenerePublisher;
import com.cartascol.generation.application.port.out.LotRepository;
import com.cartascol.generation.application.port.out.RenduCarte;
import com.cartascol.generation.application.port.out.SourcePhotos;
import com.cartascol.generation.application.port.out.StockageCartes;
import com.cartascol.generation.domain.exception.RessourceIntrouvableException;
import com.cartascol.generation.domain.model.Carte;
import com.cartascol.generation.domain.model.DonneesCarte;
import com.cartascol.generation.domain.model.Lot;
import com.cartascol.generation.domain.model.StatutCarte;
import com.cartascol.generation.domain.model.StatutLot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

/**
 * Génération d'un lot, carte par carte :
 * photo validée → rendu de la carte → ajout au fichier du lot → progression enregistrée.
 * Une carte dont la photo manque passe en ECHEC sans bloquer les autres.
 * Une panne générale (stockage indisponible) remonte : RabbitMQ réessaie et le lot repart de zéro.
 */
@Service
public class GenerationService implements GenererLotUseCase {

    private static final Logger LOG = LoggerFactory.getLogger(GenerationService.class);

    private final LotRepository lots;
    private final SourcePhotos photos;
    private final RenduCarte rendu;
    private final AssemblageLot assemblage;
    private final StockageCartes stockage;
    private final LotGenerePublisher publisher;
    private final Clock horloge;

    public GenerationService(LotRepository lots, SourcePhotos photos, RenduCarte rendu, AssemblageLot assemblage,
                             StockageCartes stockage, LotGenerePublisher publisher, Clock horloge) {
        this.lots = lots;
        this.photos = photos;
        this.rendu = rendu;
        this.assemblage = assemblage;
        this.stockage = stockage;
        this.publisher = publisher;
        this.horloge = horloge;
    }

    @Override
    public void generer(UUID lotId) {
        Lot lot = lots.trouver(lotId).orElse(null);
        if (lot == null) {
            LOG.warn("demande de génération pour un lot inconnu : {}", lotId);
            return;
        }
        if (lot.estTermine()) {
            return;
        }
        lot.demarrer();
        lots.enregistrer(lot);
        List<Carte> cartes = lots.cartes(lotId);

        try (AssemblageLot.Fichier fichier = assemblage.ouvrir(lot.getFormat())) {
            for (Carte carte : cartes) {
                genererUneCarte(lot, carte, fichier);
                lot.carteTraitee();
                lots.enregistrerAvancement(lot, carte);
            }
            boolean auMoinsUne = cartes.stream().anyMatch(c -> c.getStatut() == StatutCarte.GENEREE);
            if (auMoinsUne) {
                stockage.deposer(lot.cleFichierPrevue(), fichier.terminer(), lot.getFormat().typeMime());
            }
            lot.terminer(cartes, lot.cleFichierPrevue(), horloge.instant());
        }
        lots.enregistrer(lot);
        if (lot.getStatut() == StatutLot.GENERE) {
            long nbGenerees = cartes.stream().filter(c -> c.getStatut() == StatutCarte.GENEREE).count();
            publisher.publier(new LotGenere(lot.getId(), lot.getEtablissementId(), (int) nbGenerees,
                    lot.getFormat().name(), lot.getCleFichier()));
        }
    }

    private void genererUneCarte(Lot lot, Carte carte, AssemblageLot.Fichier fichier) {
        byte[] photo;
        try {
            photo = photos.photoTraitee(carte.getEtablissementId(), carte.getEleveId(), carte.getImageId());
        } catch (RessourceIntrouvableException e) {
            LOG.warn("carte {} sans photo : {}", carte.getMatricule(), e.getMessage());
            carte.echec();
            return;
        }
        fichier.ajouter(carte.nomFichier(), rendu.rendre(DonneesCarte.depuis(carte, lot.getNomEtablissement(), photo)));
        carte.generee();
    }
}
