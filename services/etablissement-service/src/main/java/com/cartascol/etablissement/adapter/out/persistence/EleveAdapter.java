package com.cartascol.etablissement.adapter.out.persistence;

import com.cartascol.etablissement.application.port.out.EleveRepository;
import com.cartascol.etablissement.domain.model.Eleve;
import com.cartascol.etablissement.domain.model.PageEleves;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Component
class EleveAdapter implements EleveRepository {

    /** Les matricules sont cherchés par paquets pour ne pas envoyer une requête IN géante. */
    static final int TAILLE_LOT_IN = 1000;

    private final EntityManager em;
    private final EleveJpaRepository jpa;

    EleveAdapter(EntityManager em, EleveJpaRepository jpa) {
        this.em = em;
        this.jpa = jpa;
    }

    @Override
    public void enregistrerTout(List<Eleve> eleves) {
        eleves.forEach(e -> em.persist(new EleveEntity(e.getId(), e.getClasseId(), e.getMatricule(), e.getNom(),
                e.getPrenom(), e.getDateNaissance(), e.getSexe())));
        em.flush();
    }

    @Override
    public Set<String> matriculesExistants(Collection<String> matricules) {
        Set<String> existants = new HashSet<>();
        List<String> liste = new ArrayList<>(matricules);
        for (int i = 0; i < liste.size(); i += TAILLE_LOT_IN) {
            existants.addAll(jpa.matriculesParmi(liste.subList(i, Math.min(i + TAILLE_LOT_IN, liste.size()))));
        }
        return existants;
    }

    @Override
    public PageEleves deLaClasse(UUID classeId, int page, int taille) {
        Page<EleveEntity> resultat = jpa.findByClasseId(classeId, PageRequest.of(page, taille, Sort.by("nom", "prenom")));
        List<Eleve> contenu = resultat.getContent().stream()
                .map(e -> Eleve.reconstituer(e.id, e.classeId, e.matricule, e.nom, e.prenom, e.dateNaissance, e.sexe))
                .toList();
        return new PageEleves(contenu, page, taille, resultat.getTotalElements());
    }
}
