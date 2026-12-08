package com.cartascol.shooting.application.service;

import com.cartascol.events.ElevesImportes;
import com.cartascol.events.PhotoChargee;
import com.cartascol.events.PhotoTraitee;
import com.cartascol.shooting.application.port.out.EvenementsTraites;
import com.cartascol.shooting.application.port.out.PrisePhotoRepository;
import com.cartascol.shooting.domain.model.PrisePhoto;
import com.cartascol.shooting.domain.model.StatutPhoto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EvenementsServiceTest {

    @Mock PrisePhotoRepository prises;
    @Mock EvenementsTraites traites;
    @InjectMocks EvenementsService service;

    private final UUID eventId = UUID.randomUUID();
    private final UUID etab = UUID.randomUUID();
    private final UUID classe = UUID.randomUUID();

    private PrisePhoto prise(UUID eleveId) {
        return PrisePhoto.nouvelle(eleveId, classe, etab, "Fokou Jean");
    }

    @Test
    void creeUnePriseEnAttentePourChaqueNouvelEleve() {
        UUID dejaConnu = UUID.randomUUID();
        UUID nouveau = UUID.randomUUID();
        var payload = new ElevesImportes(UUID.randomUUID(), etab, List.of(
                new ElevesImportes.EleveImporte(dejaConnu, classe, "M1", "Ngo", "Awa"),
                new ElevesImportes.EleveImporte(nouveau, classe, "M2", "Fokou", "Jean")));
        when(prises.elevesDejaConnus(anyCollection())).thenReturn(Set.of(dejaConnu));

        service.elevesImportes(eventId, payload);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<PrisePhoto>> creees = ArgumentCaptor.forClass(List.class);
        verify(prises).enregistrerNouvelles(creees.capture());
        assertThat(creees.getValue()).singleElement().satisfies(p -> {
            assertThat(p.getEleveId()).isEqualTo(nouveau);
            assertThat(p.getNomEleve()).isEqualTo("Fokou Jean");
            assertThat(p.getEtablissementId()).isEqualTo(etab);
            assertThat(p.getStatut()).isEqualTo(StatutPhoto.EN_ATTENTE);
        });
        verify(traites).marquer(eventId, "eleves.importes");
    }

    @Test
    void unEvenementDejaTraiteEstIgnore() {
        when(traites.dejaTraite(eventId)).thenReturn(true);

        service.elevesImportes(eventId, new ElevesImportes(UUID.randomUUID(), etab, List.of()));
        service.photoChargee(eventId, new PhotoChargee(UUID.randomUUID(), UUID.randomUUID(), null, "k"));
        service.photoTraitee(eventId, new PhotoTraitee(UUID.randomUUID(), UUID.randomUUID(), true, "k", 0.9, null));

        verifyNoInteractions(prises);
        verify(traites, never()).marquer(any(), any());
    }

    @Test
    void photoChargeeFaitPasserLaPriseACHARGEE() {
        UUID eleve = UUID.randomUUID();
        UUID image = UUID.randomUUID();
        PrisePhoto p = prise(eleve);
        when(prises.parEleve(eleve)).thenReturn(Optional.of(p));

        service.photoChargee(eventId, new PhotoChargee(image, eleve, null, "brutes/x.jpg"));

        assertThat(p.getStatut()).isEqualTo(StatutPhoto.CHARGEE);
        verify(prises).enregistrer(p);
        verify(traites).marquer(eventId, "photo.chargee");
    }

    @Test
    void photoTraiteeFaitPasserLaPriseAAVALIDER() {
        UUID eleve = UUID.randomUUID();
        UUID image = UUID.randomUUID();
        PrisePhoto p = prise(eleve);
        p.photoChargee(image, null);
        when(prises.parEleve(eleve)).thenReturn(Optional.of(p));

        service.photoTraitee(eventId, new PhotoTraitee(image, eleve, true, "traitees/x.jpg", 0.95, null));

        assertThat(p.getStatut()).isEqualTo(StatutPhoto.A_VALIDER);
        verify(prises).enregistrer(p);
        verify(traites).marquer(eventId, "photo.traitee");
    }

    @Test
    void ignoreLeTraitementDUneAnciennePhotoSansEnregistrer() {
        UUID eleve = UUID.randomUUID();
        PrisePhoto p = prise(eleve);
        p.photoChargee(UUID.randomUUID(), null);
        when(prises.parEleve(eleve)).thenReturn(Optional.of(p));

        service.photoTraitee(eventId, new PhotoTraitee(UUID.randomUUID(), eleve, true, "k", 0.9, null));

        verify(prises, never()).enregistrer(any());
        verify(traites).marquer(eventId, "photo.traitee");
    }

    @Test
    void ignoreLesPhotosDUnEleveInconnu() {
        when(prises.parEleve(any())).thenReturn(Optional.empty());

        service.photoChargee(eventId, new PhotoChargee(UUID.randomUUID(), UUID.randomUUID(), null, "k"));
        service.photoTraitee(UUID.randomUUID(), new PhotoTraitee(UUID.randomUUID(), UUID.randomUUID(), true, "k", 1.0, null));

        verify(prises, never()).enregistrer(any());
    }

    @Test
    void photoTraiteeArriveeAvantPhotoChargeeEstQuandMemePriseEnCompte() {
        UUID eleve = UUID.randomUUID();
        UUID image = UUID.randomUUID();
        PrisePhoto p = prise(eleve);
        when(prises.parEleve(eleve)).thenReturn(Optional.of(p));

        service.photoTraitee(eventId, new PhotoTraitee(image, eleve, true, "traitees/x.jpg", 0.9, null));
        service.photoChargee(UUID.randomUUID(), new PhotoChargee(image, eleve, null, "brutes/x.jpg"));

        assertThat(p.getStatut()).isEqualTo(StatutPhoto.A_VALIDER);
        assertThat(p.getImageId()).isEqualTo(image);
        verify(prises, org.mockito.Mockito.times(1)).enregistrer(p);
    }
}
