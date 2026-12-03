package com.cartascol.shooting.application.service;

import com.cartascol.shooting.application.port.out.PrisePhotoRepository;
import com.cartascol.shooting.application.port.out.SeanceRepository;
import com.cartascol.shooting.domain.exception.DonneeInvalideException;
import com.cartascol.shooting.domain.exception.RessourceIntrouvableException;
import com.cartascol.shooting.domain.model.PrisePhoto;
import com.cartascol.shooting.domain.model.Seance;
import com.cartascol.shooting.domain.model.StatutPhoto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShootingServiceTest {

    @Mock SeanceRepository seances;
    @Mock PrisePhotoRepository prises;
    private ShootingService service;

    private final UUID etab = UUID.randomUUID();
    private final UUID classe = UUID.randomUUID();
    private final UUID photographe = UUID.randomUUID();
    private final LocalDate aujourdhui = LocalDate.of(2026, 12, 3);

    @BeforeEach
    void preparer() {
        service = new ShootingService(seances, prises,
                Clock.fixed(Instant.parse("2026-12-03T08:00:00Z"), ZoneOffset.UTC));
    }

    @Test
    void planifieEtEnregistreUneSeance() {
        Seance s = service.planifier(etab, classe, photographe, aujourdhui.plusDays(1));

        verify(seances).enregistrer(s);
        assertThat(s.getPhotographeId()).isEqualTo(photographe);
    }

    @Test
    void refuseUneSeanceDansLePasseSelonLHorloge() {
        assertThatThrownBy(() -> service.planifier(etab, classe, photographe, aujourdhui.minusDays(1)))
                .isInstanceOf(DonneeInvalideException.class);
        verify(seances, never()).enregistrer(any());
    }

    @Test
    void listeLesSeancesDuPhotographe() {
        Seance s = Seance.planifier(etab, classe, photographe, aujourdhui, aujourdhui);
        when(seances.duPhotographe(photographe)).thenReturn(List.of(s));

        assertThat(service.seancesDuPhotographe(photographe)).containsExactly(s);
    }

    @Test
    void lesPrisesDUneSeanceSontCellesDeSaClasse() {
        Seance s = Seance.planifier(etab, classe, photographe, aujourdhui, aujourdhui);
        PrisePhoto p = PrisePhoto.nouvelle(UUID.randomUUID(), classe, etab, "Fokou Jean");
        when(seances.trouver(s.getId())).thenReturn(Optional.of(s));
        when(prises.deLaClasse(classe)).thenReturn(List.of(p));

        assertThat(service.prisesDeLaSeance(s.getId())).containsExactly(p);
    }

    @Test
    void erreur404PourUneSeanceInconnue() {
        when(seances.trouver(any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.prisesDeLaSeance(UUID.randomUUID()))
                .isInstanceOf(RessourceIntrouvableException.class);
    }

    @Test
    void renvoieLaFileDesPhotosAValider() {
        PrisePhoto p = PrisePhoto.nouvelle(UUID.randomUUID(), classe, etab, "Fokou Jean");
        when(prises.parStatut(StatutPhoto.A_VALIDER, null)).thenReturn(List.of(p));

        assertThat(service.prisesParStatut(StatutPhoto.A_VALIDER, null)).containsExactly(p);
    }

    @Test
    void calculeLAvancementDUneClasse() {
        when(prises.compterParStatut(classe)).thenReturn(Map.of(StatutPhoto.VALIDEE, 2L));

        assertThat(service.avancement(classe).total()).isEqualTo(2);
    }
}
