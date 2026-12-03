package com.cartascol.etablissement.adapter.out.persistence;

import com.cartascol.etablissement.application.port.out.ClasseRepository;
import com.cartascol.etablissement.domain.model.Classe;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
class ClasseAdapter implements ClasseRepository {

    private final EntityManager em;
    private final ClasseJpaRepository jpa;

    ClasseAdapter(EntityManager em, ClasseJpaRepository jpa) {
        this.em = em;
        this.jpa = jpa;
    }

    @Override
    public void enregistrerTout(List<Classe> classes) {
        classes.forEach(c -> em.persist(new ClasseEntity(c.getId(), c.getEtablissementId(), c.getLibelle(),
                c.getNiveau(), c.getAnneeScolaire())));
        em.flush();
    }

    @Override
    public boolean existe(UUID id) {
        return jpa.existsById(id);
    }

    @Override
    public List<Classe> deLEtablissement(UUID etablissementId) {
        return jpa.findByEtablissementIdOrderByLibelle(etablissementId).stream().map(ClasseAdapter::versDomaine).toList();
    }

    @Override
    public List<Classe> deLEtablissement(UUID etablissementId, String anneeScolaire) {
        return jpa.findByEtablissementIdAndAnneeScolaire(etablissementId, anneeScolaire).stream()
                .map(ClasseAdapter::versDomaine).toList();
    }

    private static Classe versDomaine(ClasseEntity c) {
        return Classe.reconstituer(c.id, c.etablissementId, c.libelle, c.niveau, c.anneeScolaire);
    }
}
