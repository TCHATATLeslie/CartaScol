package com.cartascol.etablissement.application.service;

import com.cartascol.etablissement.application.port.in.ConsulterEtablissementsUseCase;
import com.cartascol.etablissement.application.port.in.CreerEtablissementUseCase;
import com.cartascol.etablissement.application.port.out.ClasseRepository;
import com.cartascol.etablissement.application.port.out.EleveRepository;
import com.cartascol.etablissement.application.port.out.EtablissementRepository;
import com.cartascol.etablissement.domain.exception.ConflitException;
import com.cartascol.etablissement.domain.exception.RessourceIntrouvableException;
import com.cartascol.etablissement.domain.model.Classe;
import com.cartascol.etablissement.domain.model.Etablissement;
import com.cartascol.etablissement.domain.model.PageEleves;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class EtablissementService implements CreerEtablissementUseCase, ConsulterEtablissementsUseCase {

    static final int TAILLE_MAX = 200;

    private final EtablissementRepository etablissements;
    private final ClasseRepository classes;
    private final EleveRepository eleves;

    public EtablissementService(EtablissementRepository etablissements, ClasseRepository classes,
                                EleveRepository eleves) {
        this.etablissements = etablissements;
        this.classes = classes;
        this.eleves = eleves;
    }

    @Override
    @Transactional
    public Etablissement creer(String nom, String codeUai, String adresse) {
        Etablissement etablissement = Etablissement.creer(nom, codeUai, adresse);
        if (etablissements.existeAvecCodeUai(etablissement.getCodeUai())) {
            throw new ConflitException("un établissement avec le code UAI " + etablissement.getCodeUai() + " existe déjà");
        }
        etablissements.enregistrer(etablissement);
        return etablissement;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Etablissement> lister() {
        return etablissements.lister();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Classe> classesDe(UUID etablissementId) {
        if (!etablissements.existe(etablissementId)) {
            throw new RessourceIntrouvableException("établissement introuvable : " + etablissementId);
        }
        return classes.deLEtablissement(etablissementId);
    }

    @Override
    @Transactional(readOnly = true)
    public PageEleves elevesDe(UUID classeId, int page, int taille) {
        if (!classes.existe(classeId)) {
            throw new RessourceIntrouvableException("classe introuvable : " + classeId);
        }
        return eleves.deLaClasse(classeId, Math.max(page, 0), Math.min(Math.max(taille, 1), TAILLE_MAX));
    }
}
