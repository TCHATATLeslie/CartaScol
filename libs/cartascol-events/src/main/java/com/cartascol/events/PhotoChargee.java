package com.cartascol.events;

import java.util.UUID;

/** Payload de photo.chargee : la photo brute est stockée dans MinIO. */
public record PhotoChargee(UUID imageId, UUID eleveId, UUID seanceId, String cleBrute) {
}
