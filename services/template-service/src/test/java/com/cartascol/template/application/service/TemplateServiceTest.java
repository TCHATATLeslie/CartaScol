package com.cartascol.template.application.service;

import com.cartascol.template.application.port.out.TemplateRepository;
import com.cartascol.template.domain.exception.RessourceIntrouvableException;
import com.cartascol.template.domain.exception.TransitionInterditeException;
import com.cartascol.template.domain.model.Apparence;
import com.cartascol.template.domain.model.ChampCarte;
import com.cartascol.template.domain.model.Orientation;
import com.cartascol.template.domain.model.StatutTemplate;
import com.cartascol.template.domain.model.Template;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TemplateServiceTest {

    private static final Instant MAINTENANT = Instant.parse("2026-12-05T09:00:00Z");
    private static final Instant AVANT = Instant.parse("2026-12-01T09:00:00Z");

    @Mock TemplateRepository templates;
    private TemplateService service;

    private final UUID etab = UUID.randomUUID();
    private final UUID id = UUID.randomUUID();

    @BeforeEach
    void preparer() {
        service = new TemplateService(templates, Clock.fixed(MAINTENANT, ZoneOffset.UTC));
    }

    private Template version(int numero, StatutTemplate statut) {
        return Template.reconstituer(id, numero, etab, "Carte lycée", Apparence.parDefaut(), statut, AVANT, AVANT, 0);
    }

    @Test
    void creerEnregistreUnBrouillonDateDeMaintenant() {
        Template cree = service.creer(etab, "Carte lycée", Apparence.parDefaut());

        ArgumentCaptor<Template> enregistre = ArgumentCaptor.forClass(Template.class);
        verify(templates).enregistrer(enregistre.capture());
        assertThat(enregistre.getValue()).isSameAs(cree);
        assertThat(cree.getStatut()).isEqualTo(StatutTemplate.BROUILLON);
        assertThat(cree.getNumero()).isEqualTo(1);
        assertThat(cree.getCreeLe()).isEqualTo(MAINTENANT);
    }

    @Test
    void modifierMetAJourLeBrouillon() {
        Template brouillon = version(1, StatutTemplate.BROUILLON);
        when(templates.trouver(id, 1)).thenReturn(Optional.of(brouillon));
        Apparence sombre = new Apparence("#1A1A1A", "#FFFFFF", Orientation.PORTRAIT,
                EnumSet.of(ChampCarte.NOM_COMPLET, ChampCarte.MATRICULE), true, null);

        Template modifie = service.modifier(id, 1, "Carte sombre", sombre);

        assertThat(modifie.getNom()).isEqualTo("Carte sombre");
        assertThat(modifie.getApparence()).isEqualTo(sombre);
        assertThat(modifie.getModifieLe()).isEqualTo(MAINTENANT);
        verify(templates).enregistrer(brouillon);
    }

    @Test
    void modifierUneVersionPublieeEstRefuseEtRienNEstEnregistre() {
        when(templates.trouver(id, 1)).thenReturn(Optional.of(version(1, StatutTemplate.PUBLIE)));

        assertThatThrownBy(() -> service.modifier(id, 1, "Autre", Apparence.parDefaut()))
                .isInstanceOf(TransitionInterditeException.class);
        verify(templates, never()).enregistrer(any());
    }

    @Test
    void publierLaPremiereVersion() {
        Template v1 = version(1, StatutTemplate.BROUILLON);
        when(templates.trouver(id, 1)).thenReturn(Optional.of(v1));
        when(templates.versionPubliee(id)).thenReturn(Optional.empty());

        service.publier(id, 1);

        assertThat(v1.getStatut()).isEqualTo(StatutTemplate.PUBLIE);
        verify(templates, times(1)).enregistrer(v1);
    }

    @Test
    void publierUneNouvelleVersionArchiveLAncienneApresAvoirPublieLaNouvelle() {
        Template v1 = version(1, StatutTemplate.PUBLIE);
        Template v2 = version(2, StatutTemplate.BROUILLON);
        when(templates.trouver(id, 2)).thenReturn(Optional.of(v2));
        when(templates.versionPubliee(id)).thenReturn(Optional.of(v1));

        service.publier(id, 2);

        assertThat(v2.getStatut()).isEqualTo(StatutTemplate.PUBLIE);
        assertThat(v1.getStatut()).isEqualTo(StatutTemplate.ARCHIVE);
        assertThat(v1.getModifieLe()).isEqualTo(MAINTENANT);
        InOrder ordre = inOrder(templates);
        ordre.verify(templates).enregistrer(v2);
        ordre.verify(templates).enregistrer(v1);
    }

    @Test
    void republierLaVersionDejaPublieeEstRefuse() {
        Template v1 = version(1, StatutTemplate.PUBLIE);
        when(templates.trouver(id, 1)).thenReturn(Optional.of(v1));
        when(templates.versionPubliee(id)).thenReturn(Optional.of(v1));

        assertThatThrownBy(() -> service.publier(id, 1)).isInstanceOf(TransitionInterditeException.class);
        verify(templates, never()).enregistrer(any());
    }

    @Test
    void nouvelleVersionPartDeLaDerniereVersion() {
        when(templates.derniereVersion(id)).thenReturn(Optional.of(version(3, StatutTemplate.PUBLIE)));

        Template v4 = service.nouvelleVersion(id);

        assertThat(v4.getNumero()).isEqualTo(4);
        assertThat(v4.getTemplateId()).isEqualTo(id);
        assertThat(v4.getStatut()).isEqualTo(StatutTemplate.BROUILLON);
        assertThat(v4.getCreeLe()).isEqualTo(MAINTENANT);
        verify(templates).enregistrer(v4);
    }

    @Test
    void pasDeNouvelleVersionSiLaDerniereEstEncoreUnBrouillon() {
        when(templates.derniereVersion(id)).thenReturn(Optional.of(version(2, StatutTemplate.BROUILLON)));

        assertThatThrownBy(() -> service.nouvelleVersion(id)).isInstanceOf(TransitionInterditeException.class);
        verify(templates, never()).enregistrer(any());
    }

    @Test
    void unModeleInconnuDonneUneErreurIntrouvable() {
        when(templates.trouver(id, 9)).thenReturn(Optional.empty());
        when(templates.derniereVersion(id)).thenReturn(Optional.empty());
        when(templates.versionPubliee(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.trouver(id, 9))
                .isInstanceOf(RessourceIntrouvableException.class).hasMessageContaining("version 9");
        assertThatThrownBy(() -> service.nouvelleVersion(id)).isInstanceOf(RessourceIntrouvableException.class);
        assertThatThrownBy(() -> service.versionPubliee(id))
                .isInstanceOf(RessourceIntrouvableException.class).hasMessageContaining("aucune version publiée");
    }

    @Test
    void consulteLesVersions() {
        Template v1 = version(1, StatutTemplate.PUBLIE);
        when(templates.listerParEtablissement(etab)).thenReturn(List.of(v1));
        when(templates.trouver(id, 1)).thenReturn(Optional.of(v1));
        when(templates.versionPubliee(id)).thenReturn(Optional.of(v1));

        assertThat(service.lister(etab)).containsExactly(v1);
        assertThat(service.trouver(id, 1)).isSameAs(v1);
        assertThat(service.versionPubliee(id)).isSameAs(v1);
    }
}
