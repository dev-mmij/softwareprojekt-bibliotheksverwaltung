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
        setWidthFull();
        setAlignItems(Alignment.START);
        getStyle().set("text-align", "left").set("margin", "0")
                .set("max-width", "none").set("align-self", "flex-start");

        H2 ueberschrift = new H2(titel);
        ueberschrift.getStyle().set("margin", "0").set("align-self", "flex-start")
                .set("text-align", "left")
                .set("font-family", "var(--readly-schrift-ueberschrift)")
                .set("font-size", "2rem").set("font-weight", "600");
        Paragraph text = new Paragraph(beschreibung);
        text.getStyle().set("margin", "0").set("align-self", "flex-start")
                .set("text-align", "left").set("color", "var(--readly-text-sekundaer)");
        add(ueberschrift, text);
    }
}