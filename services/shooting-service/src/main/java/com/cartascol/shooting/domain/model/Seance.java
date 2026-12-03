package com.cartascol.shooting.domain.model;

import com.cartascol.shooting.domain.exception.DonneeInvalideException;

import java.time.LocalDate;
import java.util.UUID;

/** Une séance de prise de vue : un photographe, une classe, une date. */
public final class Seance {

    private final UUID id;
    private final UUID etablissementId;
    private final UUID classeId;
    private final UUID photographeId;
    private final LocalDate datePrevue;
    private final StatutSeance statut;

    private Seance(UUID id, UUID etablissementId, UUID classeId, UUID photographeId, LocalDate datePrevue,
                   StatutSeance statut) {
        this.id = id;
        this.etablissementId = etablissementId;
        this.classeId = classeId;
        this.photographeId = photographeId;
        this.datePrevue = datePrevue;
        this.statut = statut;
    }

    /** Planifie une séance ; la date ne peut pas être passée par rapport à « aujourd'hui ». */
    public static Seance planifier(UUID etablissementId, UUID classeId, UUID photographeId, LocalDate datePrevue,
                                   LocalDate aujourdhui) {
        if (etablissementId == null) {
            throw new DonneeInvalideException("etablissementId", "établissement obligatoire");
        }
        if (classeId == null) {
            throw new DonneeInvalideException("classeId", "classe obligatoire");
        }
        if (photographeId == null) {
            throw new DonneeInvalideException("photographeId", "photographe obligatoire");
        }
        if (datePrevue == null) {
            throw new DonneeInvalideException("datePrevue", "date obligatoire");
        }
        if (datePrevue.isBefore(aujourdhui)) {
            throw new DonneeInvalideException("datePrevue", "la date de la séance ne peut pas être passée");
        }
        return new Seance(UUID.randomUUID(), etablissementId, classeId, photographeId, datePrevue,
                StatutSeance.PLANIFIEE);
    }

    public static Seance reconstituer(UUID id, UUID etablissementId, UUID classeId, UUID photographeId,
                                      LocalDate datePrevue, StatutSeance statut) {
        return new Seance(id, etablissementId, classeId, photographeId, datePrevue, statut);
    }

    public UUID getId() { return id; }
    public UUID getEtablissementId() { return etablissementId; }
    public UUID getClasseId() { return classeId; }
    public UUID getPhotographeId() { return photographeId; }
    public LocalDate getDatePrevue() { return datePrevue; }
    public StatutSeance getStatut() { return statut; }
}
