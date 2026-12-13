package com.softwareprojekt.gruppe8.konto.service;

import com.softwareprojekt.gruppe8.konto.repository.FreundschaftRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Kleine Hilfsklasse fuer die Freundschaftspruefung aus anderen Services.
 *
 * <p>Sie greift nur auf das Repository zu und haengt nicht an
 * {@link FreundschaftService}. Dadurch bleibt der Abhaengigkeitsgraph
 * azyklisch: {@code FreundschaftService} -> {@code NachrichtService} ->
 * {@code FreundschaftLookup}.</p>
 */
@Component
@Transactional(readOnly = true)
public class FreundschaftLookup {

    private final FreundschaftRepository freundschaftRepository;

    public FreundschaftLookup(FreundschaftRepository freundschaftRepository) {
        this.freundschaftRepository = freundschaftRepository;
    }

    public boolean sindBefreundet(Long userA, Long userB) {
        if (userA == null || userB == null || userA.equals(userB)) {
            return false;
        }
        return freundschaftRepository.sindBefreundet(userA, userB);
    }
}
