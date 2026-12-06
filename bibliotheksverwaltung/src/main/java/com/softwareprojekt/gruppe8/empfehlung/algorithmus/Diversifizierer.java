package com.softwareprojekt.gruppe8.empfehlung.algorithmus;

import java.util.HashMap;
import java.util.Map;

/**
 * Erhöht die Vielfalt der einzelnen Empfehlungsrunden. Dazu zählt die Klasse, wie viele Bücher je Autor und
 * je Genre bereits in einer Runde vorkommen, und prüft, ob ein weiterer Kandidat die Höchstgrenzen einhält.
 * Bei Genres zählt pro Buch nur das Genre, das der Benutzer am stärksten gewichtet.
 *
 * @author Niklas Prell
 */
public class Diversifizierer {
    private final Map<Long, Integer> anzahlProAutor;
    private final Map<Long, Integer> anzahlProGenre;
    private final int maxProAutor;
    private final int maxProGenre;
    private final Interessenprofil interessenprofil;

    /**
     * Erzeugt einen Diversifizierer für eine neue Empfehlungsrunde.
     *
     * @param maxProAutor      Höchstanzahl an Bücher desselben Autors pro Runde
     * @param maxProGenre      Höchstanzahl an Büchern desselben Genres pro Runde
     * @param interessenprofil Interessenprofil des Benutzers, um das stärkste Genre eines Buches zu bestimmen
     */
    public Diversifizierer(int maxProAutor, int maxProGenre, Interessenprofil interessenprofil) {
        anzahlProAutor = new HashMap<>();
        anzahlProGenre = new HashMap<>();
        this.maxProAutor = maxProAutor;
        this.maxProGenre = maxProGenre;
        this.interessenprofil = interessenprofil;
    }

    /**
     * Prüft, ob ein Kandidat noch als Vorschlag in eine Empfehlung aufgenommen werden darf. Das ist der Fall, wenn
     * weder einer seiner Autoren noch sein stärkstes Genre die jeweilige Höchstgrenze bereits erreicht haben.
     *
     * @param kandidat zu prüfender Kandidat
     * @return {@code true}, wenn der Kandidat beide Grenzen einhält
     */
    public boolean istErlaubt(Kandidat kandidat) {
        for (Long autorId : kandidat.buch().autoren().keySet()) {
            if (anzahlProAutor.getOrDefault(autorId, 0) >= maxProAutor) {
                return false;
            }
        }
        Long genreId = interessenprofil.getStaerkstesGenre(kandidat.buch()).orElse(null);
        if (genreId != null && anzahlProGenre.getOrDefault(genreId, 0) >= maxProGenre) {
            return false;
        }
        return true;
    }

    /**
     * Zählt einen ausgewählten Kandidaten bei jedem seiner Autoren und bei seinem stärksten Genre um eins hoch.
     *
     * @param kandidat in die Runde aufgenommener Kandidat
     */
    public void registriere(Kandidat kandidat) {
        for (Long autorId : kandidat.buch().autoren().keySet()) {
            anzahlProAutor.put(autorId, anzahlProAutor.getOrDefault(autorId, 0) + 1);
        }
        Long genreId = interessenprofil.getStaerkstesGenre(kandidat.buch()).orElse(null);
        if (genreId != null) {
            anzahlProGenre.put(genreId, anzahlProGenre.getOrDefault(genreId, 0) + 1);
        }
    }
}
