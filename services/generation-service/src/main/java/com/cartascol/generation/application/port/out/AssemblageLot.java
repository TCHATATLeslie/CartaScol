package com.cartascol.generation.application.port.out;

import com.cartascol.generation.domain.model.FormatLot;

import java.nio.file.Path;

/**
 * Réunit les cartes d'un lot dans un seul fichier, écrit au fur et à mesure sur le disque
 * (2000 cartes ne tiennent pas en mémoire). Une stratégie par format (patron Strategy) : PDF ou ZIP de PNG.
 */
public interface AssemblageLot {

    Fichier ouvrir(FormatLot format);

    interface Fichier extends AutoCloseable {

        void ajouter(String nom, byte[] png);

        /** Termine le fichier et renvoie son emplacement sur le disque. */
        Path terminer();

        /** Supprime le fichier temporaire. */
        @Override
        void close();
    }
}
