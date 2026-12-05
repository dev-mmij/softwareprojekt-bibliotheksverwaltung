package com.softwareprojekt.gruppe8.bibliothek.views;

import com.softwareprojekt.gruppe8.bibliothek.entity.Lesestatus;
import com.softwareprojekt.gruppe8.katalog.entity.Autor;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;

import java.util.stream.Collectors;

// Eine Karte fuer ein Buch. Wird in Bibliothek, Wunschliste, Regal und Readlist benutzt.
// Was unten auf der Karte steht (Datum, Buttons) bestimmt die jeweilige View.
public class BuchKarte extends Div {

    // dasselbe Platzhalterbild wie auf der For-You-Seite
    static final String PLATZHALTER_COVER = "/images/cover-placeholder.png";

    private final Div zusatz = new Div(); // leere Bereiche, die später von der View befüllt werden (Status, Info, Buttons)
    private final Span info = new Span();
    private final Div aktionen = new Div();

    public BuchKarte(Buch buch) {
        addClassName("buch-karte"); // CSS-Klasse

        Image cover = new Image(coverAdresse(buch), "Cover von " + buch.getTitel());
        cover.addClassName("buch-karte-cover");
        // wenn das Bild nicht geladen werden kann, Platzhalter anzeigen
        cover.getElement().addEventListener("error", event -> cover.setSrc(PLATZHALTER_COVER));

        Span titel = new Span(buch.getTitel());
        titel.addClassName("buch-karte-titel");
        // alle Autoren mit Komma getrennt in einem Text
        Span autoren = new Span(buch.getAutoren().stream()
                .map(Autor::getName)
                .collect(Collectors.joining(", ")));
        autoren.addClassName("buch-karte-autoren");

        info.addClassName("buch-karte-info");
        aktionen.addClassName("buch-karte-aktionen");

        Div fuss = new Div(info, aktionen);
        fuss.addClassName("buch-karte-fuss");

        Div details = new Div(titel, autoren, zusatz, fuss);
        details.addClassName("buch-karte-details");

        add(cover, details); // Aufbau: links das Cover, rechts Titel, Autoren, Status und unten Info + Buttons
    }

    // zeigt den Lesestatus als kleines rundes Feld an
    public void zeigeStatus(Lesestatus status) {
        Span chip = new Span(status != null ? status.getAnzeigename() : "Ohne Status");
        chip.addClassName("buch-karte-chip");
        zusatz.add(chip);
    }

    // fuer die Readlist: Platznummer ganz links
    public void zeigePosition(Integer position) {
        Span nummer = new Span(position != null ? String.valueOf(position) : "");
        nummer.addClassName("buch-karte-position");
        addComponentAsFirst(nummer); // ganz vorne einfügen, also noch vor das Cover
    }

    // Text unten links, z.B. "Hinzugefügt am ..."
    public void setInfo(String text) {
        info.setText(text);
    }

    // Buttons unten rechts
    public void addAktion(Component... komponenten) {
        aktionen.add(komponenten); // Component... = man kann beliebig viele Buttons auf einmal übergeben
    }

    // static und ohne private, damit die RegalKarte das auch benutzen kann
    static String coverAdresse(Buch buch) {
        String url = buch.getCoverUrl();
        return url != null && !url.isBlank() ? url : PLATZHALTER_COVER; // kein Cover hinterlegt = Platzhalterbild
    }
}