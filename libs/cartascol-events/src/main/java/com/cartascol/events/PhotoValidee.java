package com.cartascol.events;

import java.util.UUID;

/** Payload de photo.validee : l'opérateur a validé la photo. */
public record PhotoValidee(UUID eleveId, UUID imageId, UUID etablissementId, UUID classeId, UUID validePar) {
}
