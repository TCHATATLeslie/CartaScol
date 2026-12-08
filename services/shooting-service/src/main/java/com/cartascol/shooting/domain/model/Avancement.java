package com.cartascol.shooting.domain.model;

import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

/** Nombre de photos par statut pour une classe (écran « Avancement » du gestionnaire). */
public record Avancement(UUID classeId, Map<StatutPhoto, Long> parStatut) {

    public Avancement {
        Map<StatutPhoto, Long> complet = new EnumMap<>(StatutPhoto.class);
        for (StatutPhoto s : StatutPhoto.values()) {
            complet.put(s, parStatut.getOrDefault(s, 0L));
        }
        parStatut = Map.copyOf(complet);
    }

    public long total() {
        return parStatut.values().stream().mapToLong(Long::longValue).sum();
    }

    /** Pourcentage de photos validées, arrondi à l'entier. */
    public int pourcentageValide() {
        long total = total();
        return total == 0 ? 0 : (int) Math.round(100.0 * parStatut.get(StatutPhoto.VALIDEE) / total);
    }
}
