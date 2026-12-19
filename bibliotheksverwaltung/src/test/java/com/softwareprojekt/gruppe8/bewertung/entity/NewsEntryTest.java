package com.softwareprojekt.gruppe8.bewertung.entity;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Prüft die Validierung von Titel und Text in NewsEntry.
 *
 * @author Moritz Rohla
 */
class NewsEntryTest {

    @Test
    void setTitle_genau200Zeichen_istErlaubt() {
        NewsEntry entry = new NewsEntry();
        String titel = "a".repeat(200);
        entry.setTitle(titel);
        assertEquals(titel, entry.getTitle());
    }

    @Test
    void setTitle_201Zeichen_wirftException() {
        NewsEntry entry = new NewsEntry();
        assertThrows(IllegalArgumentException.class, () -> entry.setTitle("a".repeat(201)));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" "})
    void setTitle_leererTitel_wirftException(String titel) {
        NewsEntry entry = new NewsEntry();
        assertThrows(IllegalArgumentException.class, () -> entry.setTitle(titel));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" "})
    void setText_leererText_wirftException(String text) {
        NewsEntry entry = new NewsEntry();
        assertThrows(IllegalArgumentException.class, () -> entry.setText(text));
    }

    @Test
    void setText_gueltigerText_wirdGespeichert() {
        NewsEntry entry = new NewsEntry();
        entry.setText("Vitamalz");
        assertEquals("Vitamalz", entry.getText());
    }
}