package com.softwareprojekt.gruppe8.bewertung.service;

import com.softwareprojekt.gruppe8.konto.entity.Profil;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Ermittelt den Namen, der anderen Nutzern angezeigt wird: der Anzeigename aus dem
 * Profil, sonst die E-Mail-Adresse.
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
        if (profil != null && profil.getAnzeigename() != null && !profil.getAnzeigename().isBlank()) {
            return profil.getAnzeigename().trim();
        }
        String email = user.getEmail();
        return email == null || email.isBlank() ? UNBEKANNT : email;
    }

    /**
     * Lädt die Namen für mehrere Nutzer mit einer einzigen Abfrage.
     */
    static Map<Long, String> fuerIds(UserRepository userRepository, Collection<Long> ids) {
        Set<Long> eindeutig = new HashSet<>();
        for (Long id : ids) {
            if (Objects.nonNull(id)) {
                eindeutig.add(id);
            }
        }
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