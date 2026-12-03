package com.cartascol.etablissement.application.port.in;

import com.cartascol.etablissement.domain.model.Classe;
import com.cartascol.etablissement.domain.model.Etablissement;
import com.cartascol.etablissement.domain.model.PageEleves;

import java.util.List;
import java.util.UUID;

public interface ConsulterEtablissementsUseCase {

    List<Etablissement> lister();

    List<Classe> classesDe(UUID etablissementId);

    PageEleves elevesDe(UUID classeId, int page, int taille);
}
