package com.cartascol.events;

import java.util.UUID;

/** Payload de photo.traitee : résultat du recadrage (succès ou échec). */
public record PhotoTraitee(UUID imageId, UUID eleveId, boolean succes, String cleTraitee,
                           Double scoreQualite, String erreur) {
}
