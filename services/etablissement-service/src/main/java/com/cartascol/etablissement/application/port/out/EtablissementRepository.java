package com.cartascol.etablissement.application.port.out;

import com.cartascol.etablissement.domain.model.Etablissement;

import java.util.List;
import java.util.UUID;

public interface EtablissementRepository {

    void enregistrer(Etablissement etablissement);

    boolean existe(UUID id);

    boolean existeAvecCodeUai(String codeUai);

    List<Etablissement> lister();
}
