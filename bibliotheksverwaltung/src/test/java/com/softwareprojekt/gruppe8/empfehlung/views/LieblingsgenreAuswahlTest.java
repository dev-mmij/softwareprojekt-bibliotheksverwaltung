package com.softwareprojekt.gruppe8.empfehlung.views;

import com.softwareprojekt.gruppe8.empfehlung.dto.GenreAuswahlDto;
import com.vaadin.flow.component.button.Button;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class LieblingsgenreAuswahlTest {
    private static final Long FANTASY = 1L, KRIMI = 2L;

    private LieblingsgenreAuswahl auswahl;
    private Set<Long> gespeicherteAuswahl = new HashSet<>();
    private Button fantasyButton;

    @BeforeEach
    void setUp() {
        auswahl = new LieblingsgenreAuswahl(
                List.of(new GenreAuswahlDto(FANTASY, "Fantasy"), new GenreAuswahlDto(KRIMI, "Krimi")),
                ids -> gespeicherteAuswahl = ids);
        fantasyButton = (Button) auswahl.getChildren().toList().getFirst();
    }

    @Test
    void klickWaehltGenreAusUndMeldetDieseAuswahl() {
        fantasyButton.click();

        assertEquals(Set.of(FANTASY), gespeicherteAuswahl);
        assertTrue(fantasyButton.hasClassName("ausgewaehlt"));
        assertEquals(Set.of(FANTASY), gespeicherteAuswahl);
    }

    @Test
    void zweiterKlickWaehltGenreWiederAb() {
        fantasyButton.click();
        fantasyButton.click();

        assertTrue(gespeicherteAuswahl.isEmpty());
        assertFalse(fantasyButton.hasClassName("ausgewaehlt"));
    }
}