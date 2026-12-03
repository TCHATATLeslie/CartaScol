package com.cartascol.generation.application.service;

import com.cartascol.events.ElevesImportes;
import com.cartascol.events.PhotoValidee;
import com.cartascol.generation.application.port.out.ElevesPretsRepository;
import com.cartascol.generation.application.port.out.EvenementsTraites;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ElevesPretsServiceTest {

    @Mock ElevesPretsRepository eleves;
    @Mock EvenementsTraites traites;
    @InjectMocks ElevesPretsService service;

    private final UUID eventId = UUID.randomUUID();
    private final UUID etab = UUID.randomUUID();

    @Test
    void ajouteLesElevesImportes() {
        var liste = List.of(new ElevesImportes.EleveImporte(UUID.randomUUID(), UUID.randomUUID(), "M1", "Fokou", "Jean"));

        service.elevesImportes(eventId, new ElevesImportes(UUID.randomUUID(), etab, liste));

        verify(eleves).ajouterSiAbsents(etab, liste);
        verify(traites).marquer(eventId, "eleves.importes");
    }

    @Test
    void attacheLaPhotoValidee() {
        UUID eleve = UUID.randomUUID();
        UUID image = UUID.randomUUID();
        when(eleves.attacherPhoto(eleve, image)).thenReturn(true);

        service.photoValidee(eventId, new PhotoValidee(eleve, image, etab, UUID.randomUUID(), UUID.randomUUID()));

        verify(traites).marquer(eventId, "photo.validee");
    }

    @Test
    void unePhotoPourUnEleveInconnuEstQuandMemeMarqueeTraitee() {
        when(eleves.attacherPhoto(any(), any())).thenReturn(false);

        service.photoValidee(eventId, new PhotoValidee(UUID.randomUUID(), UUID.randomUUID(), etab, null, null));

        verify(traites).marquer(eventId, "photo.validee");
    }

    @Test
    void unEvenementDejaTraiteEstIgnore() {
        when(traites.dejaTraite(eventId)).thenReturn(true);

        service.elevesImportes(eventId, new ElevesImportes(UUID.randomUUID(), etab, List.of()));
        service.photoValidee(eventId, new PhotoValidee(UUID.randomUUID(), UUID.randomUUID(), etab, null, null));

        verifyNoInteractions(eleves);
        verify(traites, never()).marquer(any(), any());
    }
}
