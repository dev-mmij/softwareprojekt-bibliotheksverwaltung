package com.softwareprojekt.gruppe8.bewertung.service;

import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import org.springframework.security.access.AccessDeniedException;

/**
 * Liefert den angemeldeten Nutzer oder verweigert den Zugriff, wenn niemand angemeldet ist.
 *
 * @author Moritz Rohla
 */

final class Anmeldung {

    private Anmeldung() {
    }

    static User erforderlich(AuthenticatedUser authenticatedUser) {
        return authenticatedUser.get()
                .orElseThrow(() -> new AccessDeniedException("Bitte zuerst anmelden."));
    }
}