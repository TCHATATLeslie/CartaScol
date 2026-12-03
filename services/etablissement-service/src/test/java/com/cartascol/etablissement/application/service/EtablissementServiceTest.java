package com.cartascol.etablissement.application.service;

import com.cartascol.etablissement.application.port.out.ClasseRepository;
import com.cartascol.etablissement.application.port.out.EleveRepository;
import com.cartascol.etablissement.application.port.out.EtablissementRepository;
import com.cartascol.etablissement.domain.exception.ConflitException;
import com.cartascol.etablissement.domain.exception.RessourceIntrouvableException;
import com.cartascol.etablissement.domain.model.Classe;
import com.cartascol.etablissement.domain.model.Etablissement;
import com.cartascol.etablissement.domain.model.PageEleves;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EtablissementServiceTest {

    @Mock EtablissementRepository etablissements;
    @Mock ClasseRepository classes;
    @Mock EleveRepository eleves;
    @InjectMocks EtablissementService service;

    @Test
    void creeEtEnregistreUnEtablissement() {
        Etablissement e = service.creer("Lycée de Douala", "uai1", null);

        assertThat(e.getCodeUai()).isEqualTo("UAI1");
        verify(etablissements).enregistrer(e);
    }

    @Test
    void refuseUnCodeUaiDejaUtilise() {
        when(etablissements.existeAvecCodeUai("UAI1")).thenReturn(true);

        assertThatThrownBy(() -> service.creer("Lycée", "UAI1", null)).isInstanceOf(ConflitException.class);
        verify(etablissements, never()).enregistrer(any());
    }

    @Test
    void listeLesEtablissements() {
        var e = Etablissement.creer("L", "U", null);
        when(etablissements.lister()).thenReturn(List.of(e));

        assertThat(service.lister()).containsExactly(e);
    }

    @Test
    void listeLesClassesDUnEtablissement() {
        UUID id = UUID.randomUUID();
        var c = Classe.creer(id, "6e A", "6e", "2026-2027");
        when(etablissements.existe(id)).thenReturn(true);
        when(classes.deLEtablissement(id)).thenReturn(List.of(c));

        assertThat(service.classesDe(id)).containsExactly(c);
    }

    @Test
    void erreur404SiLEtablissementNExistePas() {
        assertThatThrownBy(() -> service.classesDe(UUID.randomUUID()))
                .isInstanceOf(RessourceIntrouvableException.class);
    }

    @Test
    void borneLaPaginationDesEleves() {
        UUID classeId = UUID.randomUUID();
        var page = new PageEleves(List.of(), 0, 200, 0);
        when(classes.existe(classeId)).thenReturn(true);
        when(eleves.deLaClasse(classeId, 0, 200)).thenReturn(page);

        assertThat(service.elevesDe(classeId, -3, 5000)).isSameAs(page);
    }

    @Test
    void erreur404SiLaClasseNExistePas() {
        assertThatThrownBy(() -> service.elevesDe(UUID.randomUUID(), 0, 50))
                .isInstanceOf(RessourceIntrouvableException.class);
    }
}
