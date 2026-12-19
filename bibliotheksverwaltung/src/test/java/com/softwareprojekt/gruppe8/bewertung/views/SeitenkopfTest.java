package com.softwareprojekt.gruppe8.bewertung.views;

import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

/**
 * Prüft, ob der Seitenkopf die Überschrift vor der Beschreibung anzeigt.
 *
 * @author Moritz Rohla
 */
class SeitenkopfTest {

    @Test
    void seitenkopf_zeigtTitelUndBeschreibungInDerRichtigenReihenfolge() {
        Seitenkopf kopf = new Seitenkopf("Newsfeed", "Neuigkeiten aus deinem Freundeskreis.");

        var elemente = kopf.getChildren().toList();
        assertEquals(2, elemente.size());
        H2 titel = assertInstanceOf(H2.class, elemente.get(0));
        Paragraph beschreibung = assertInstanceOf(Paragraph.class, elemente.get(1));
        assertEquals("Newsfeed", titel.getText());
        assertEquals("Neuigkeiten aus deinem Freundeskreis.", beschreibung.getText());
    }
}