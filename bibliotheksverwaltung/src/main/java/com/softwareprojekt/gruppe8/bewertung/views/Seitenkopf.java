package com.softwareprojekt.gruppe8.bewertung.views;

import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;

/**
 * Wiederverwendbarer Kopfbereich einer Seite aus Überschrift und kurzer Beschreibung,
 * linksbündig ausgerichtet.
 *
 * @author Moritz Rohla
 */
public class Seitenkopf extends VerticalLayout {

    public Seitenkopf(String titel, String beschreibung) {
        setPadding(false);
        setSpacing(false);
        addClassName("bewertung-seitenkopf");

        H2 ueberschrift = new H2(titel);
        ueberschrift.addClassName("bewertung-seitentitel");
        Paragraph text = new Paragraph(beschreibung);
        text.addClassName("bewertung-seitenbeschreibung");
        add(ueberschrift, text);
    }
}