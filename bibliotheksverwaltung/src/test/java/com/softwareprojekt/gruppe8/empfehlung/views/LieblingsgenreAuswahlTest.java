package com.softwareprojekt.gruppe8.empfehlung.views;

import com.softwareprojekt.gruppe8.empfehlung.dto.GenreAuswahlDto;
import com.vaadin.flow.component.button.Button;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testet das Aus- und Abwählen von Genres in der {@link LieblingsgenreAuswahl} per Klick
 * und dass die neue Auswahl jeweils weitergegeben wird.
 *
 * @author Niklas Prell
 */
class LieblingsgenreAuswahlTest {
    private static final Long FANTASY = 1L, KRIMI = 2L;

    private LieblingsgenreAuswahl auswahl;
    // Hält fest, welche Auswahl die LieblingsgenreAuswahl zuletzt weitergegeben hat
    private Set<Long> gemeldeteAuswahl = new HashSet<>();
    private Button fantasyButton;

    /**
     * Erzeugt eine Auswahl mit zwei Genres. Jede Änderung der Auswahl wird in {@code gemeldeteAuswahl} geschrieben.
     */
    @BeforeEach
    void setUp() {
        auswahl = new LieblingsgenreAuswahl(
                List.of(new GenreAuswahlDto(FANTASY, "Fantasy"), new GenreAuswahlDto(KRIMI, "Krimi")),
                ids -> gemeldeteAuswahl = ids);
        fantasyButton = (Button) auswahl.getChildren().toList().getFirst();
    }

    @Test
    void klickWaehltGenreAusUndMeldetDieseAuswahl() {
        fantasyButton.click();

        assertEquals(Set.of(FANTASY), gemeldeteAuswahl);
        assertTrue(fantasyButton.hasClassName("ausgewaehlt"));
        assertEquals(Set.of(FANTASY), gemeldeteAuswahl);
    }

    @Test
    void zweiterKlickWaehltGenreWiederAb() {
        fantasyButton.click();
        fantasyButton.click();

        assertTrue(gemeldeteAuswahl.isEmpty());
        assertFalse(fantasyButton.hasClassName("ausgewaehlt"));
    }
}