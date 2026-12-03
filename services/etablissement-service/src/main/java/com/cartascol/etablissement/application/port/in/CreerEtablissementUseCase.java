package com.cartascol.etablissement.application.port.in;

import com.cartascol.etablissement.domain.model.Etablissement;

public interface CreerEtablissementUseCase {

    Etablissement creer(String nom, String codeUai, String adresse);
}
