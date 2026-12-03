package com.cartascol.etablissement.application.port.out;

import com.cartascol.etablissement.domain.model.Classe;

import java.util.List;
import java.util.UUID;

public interface ClasseRepository {

    void enregistrerTout(List<Classe> classes);

    boolean existe(UUID id);

    List<Classe> deLEtablissement(UUID etablissementId);

    List<Classe> deLEtablissement(UUID etablissementId, String anneeScolaire);
}
