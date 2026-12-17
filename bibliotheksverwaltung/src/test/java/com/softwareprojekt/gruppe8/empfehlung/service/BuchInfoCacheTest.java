package com.softwareprojekt.gruppe8.empfehlung.service;

import com.softwareprojekt.gruppe8.empfehlung.algorithmus.BuchInfo;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.repository.BuchRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testet den {@link BuchInfoCache}. Innerhalb der Gültigkeit werden die
 * zwischengespeicherten Bücher geliefert, nach dem Leeren wird der Katalog neu geladen.
 *
 * @author Niklas Prell
 */
@SpringBootTest
@Transactional
class BuchInfoCacheTest {
    @Autowired
    private BuchInfoCache buchInfoCache;
    @Autowired
    private BuchRepository buchRepository;

    @BeforeEach
    void setUp() {
        buchInfoCache.leere();
    }

    @AfterEach
    void cleanUp() {
        buchInfoCache.leere();
    }

    /**
     * Prüft, ob ein Buch mit der angegebenen ID in den geladenen Büchern enthalten ist.
     *
     * @param buecher geladene Bücher
     * @param buchId  gesuchte Buch-ID
     * @return {@code true}, wenn das Buch enthalten ist
     */
    private boolean enthaelt(List<BuchInfo> buecher, Long buchId) {
        return buecher.stream().anyMatch(buch -> buch.id().equals(buchId));
    }

    @Test
    void zweiterZugriffLiefertZwischengespeicherteBuecher() {
        List<BuchInfo> ersterZugriff = buchInfoCache.ladeBuecher();
        List<BuchInfo> zweiterZugriff = buchInfoCache.ladeBuecher();

        // Wird nicht neu geladen, ist es exakt dieselbe Liste. Prüft also, ob der Cache nicht ständig neu lädt
        assertSame(ersterZugriff, zweiterZugriff);
    }

    @Test
    void neuesBuchErscheintErstNachDemLeeren() {
        buchInfoCache.ladeBuecher();
        Buch buch = new Buch();
        buch.setTitel("Test-Buch"); // Muss gesetzt werden, damit das Speichern möglich ist
        buch.setGenres(Set.of());
        buch.setAutoren(Set.of());
        buchRepository.save(buch);

        // Innerhalb der Gültigkeit kennt der Cache das neue Buch noch nicht
        assertFalse(enthaelt(buchInfoCache.ladeBuecher(), buch.getId()));

        buchInfoCache.leere();

        // Nach dem Leeren wird der Katalog neu geladen und enthält das Buch
        assertTrue(enthaelt(buchInfoCache.ladeBuecher(), buch.getId()));
    }
}