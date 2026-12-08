package com.softwareprojekt.gruppe8.bewertung.service;

import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import org.springframework.security.access.AccessDeniedException;

/**
 * Gemeinsame Anmeldeprüfung der Services im Paket bewertung: Liefert den angemeldeten
 * Nutzer oder wirft eine AccessDeniedException, wenn niemand angemeldet ist.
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