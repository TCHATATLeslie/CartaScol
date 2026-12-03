package com.cartascol.shooting.application.port.out;

import com.cartascol.events.PhotoValidee;

/** Prévient generation-service et notification-service qu'une photo est validée. */
public interface PhotoValideePublisher {

    void publier(PhotoValidee payload);
}
