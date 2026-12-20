package com.softwareprojekt.gruppe8.bewertung.service;

import com.softwareprojekt.gruppe8.konto.entity.Profil;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Verwendet den Anzeigenamen aus dem Profil, ersatzweise die E-Mail-Adresse.
 * Fehlen beide Angaben, wird „Unbekannt“ angezeigt.
 *
 * @author Moritz Rohla
 */

final class Anzeigename {

    static final String UNBEKANNT = "Unbekannt";

    private Anzeigename() {
    }

    static String von(User user) {
        if (user == null) {
            return UNBEKANNT;
        }
        Profil profil = user.getProfil();
        String name = profil == null ? null : profil.getAnzeigename();
        if (name != null && !name.isBlank()) {
            return name.trim();
        }

        String email = user.getEmail();
        return email == null || email.isBlank() ? UNBEKANNT : email;
    }

    // Jede Nutzer-ID wird pro Aufruf nur einmal berücksichtigt.
    static Map<Long, String> fuerIds(UserRepository userRepository, Collection<Long> ids) {
        Set<Long> eindeutig = new HashSet<>(ids);
        eindeutig.remove(null);

        Map<Long, String> namen = new HashMap<>();
        if (eindeutig.isEmpty()) {
            return namen;
        }
        for (User user : userRepository.findAllById(eindeutig)) {
            namen.put(user.getId(), von(user));
        }
        return namen;
    }
}