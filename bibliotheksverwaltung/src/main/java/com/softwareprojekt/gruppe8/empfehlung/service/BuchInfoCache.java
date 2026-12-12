package com.softwareprojekt.gruppe8.empfehlung.service;

import com.softwareprojekt.gruppe8.empfehlung.algorithmus.BuchInfo;
import com.softwareprojekt.gruppe8.katalog.entity.Autor;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.entity.Genre;
import com.softwareprojekt.gruppe8.katalog.service.BuchService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Zwischenspeicher für die Bücher, die der Empfehlungsalgorithmus bewertet. Sorgt dafür,
 * dass nicht jede Empfehlungsrunde den ganzen Katalog aus der Datenbank lädt.
 * Ist der Zwischenspeicher älter als {@link #GUELTIGKEITSDAUER}, wird er beim nächsten
 * Zugriff neu geladen.
 *
 * @author Niklas Prell
 */
@Component
public class BuchInfoCache {

    /**
     * Dauer, wie lange die zwischengespeicherten Bücher gültig sind.
     */
    private static final Duration GUELTIGKEITSDAUER = Duration.ofMinutes(5);

    private final BuchService buchService;
    private final Clock uhr;
    private List<BuchInfo> buecher; // null, solange noch nichts geladen wurde
    private Instant letzterLadeZeitpunkt;

    /**
     * Erzeugt einen neuen Cache für die Empfehlungen mit der Systemzeit.
     *
     * @param buchService Service zum Laden aller Bücher
     */
    public BuchInfoCache(BuchService buchService) {
        this.buchService = buchService;
        uhr = Clock.systemUTC();
    }

    /**
     * Liefert alle Bücher als {@link BuchInfo}. Beim ersten Aufruf und nach Ablauf der Gültigkeit werden sie
     * aus der Datenbank geladen, sonst aus dem Cache selbst.
     *
     * @return Liste aller Bücher
     */
    @Transactional
    public synchronized List<BuchInfo> ladeBuecher() {
        if (buecher == null || istAbgelaufen()) {
            buecher = buchService.findAllBuecher().stream().map(this::zuBuchInfo).toList();
            letzterLadeZeitpunkt = uhr.instant();
        }
        return buecher;
    }

    /**
     * Verwirft die zwischengespeicherten Bücher, sodass sie beim nächsten Zugriff neu geladen werden.
     */
    public synchronized void leere() {
        buecher = null;
    }

    /**
     * Prüft, ob die Gültigkeitsdauer seit dem letzten Laden abgelaufen ist.
     *
     * @return {@code true}, wenn die Gültigkeitsdauer überschritten ist
     */
    private boolean istAbgelaufen() {
        return !uhr.instant().isBefore(letzterLadeZeitpunkt.plus(GUELTIGKEITSDAUER));
    }

    /**
     * Wandelt eine Buch-Entity in eine unveränderliche {@link BuchInfo} für den Algorithmus um.
     *
     * @param buch umzuwandelndes Buch
     * @return BuchInfo mit ID, Titel, Genres und Autoren des Buches
     */
    private BuchInfo zuBuchInfo(Buch buch) {
        Map<Long, String> genres = new HashMap<>();
        Map<Long, String> autoren = new HashMap<>();
        for (Genre genre : buch.getGenres()) {
            genres.put(genre.getId(), genre.getBezeichnung());
        }
        for (Autor autor : buch.getAutoren()) {
            autoren.put(autor.getId(), autor.getName());
        }
        return new BuchInfo(buch.getId(), buch.getTitel(), Map.copyOf(genres), Map.copyOf(autoren));
    }
}
