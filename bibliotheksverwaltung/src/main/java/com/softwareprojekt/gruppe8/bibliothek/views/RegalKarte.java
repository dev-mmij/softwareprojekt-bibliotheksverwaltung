package com.softwareprojekt.gruppe8.bibliothek.views;

import com.softwareprojekt.gruppe8.bibliothek.entity.Bibliothekseintrag;
import com.softwareprojekt.gruppe8.bibliothek.entity.Regal;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.RouteParameters;
import com.vaadin.flow.router.RouterLink;

import java.util.Comparator;

// Karte für ein Regal: kleine Cover-Vorschau, Name als Link, Beschreibung, unten Info und Buttons
public class RegalKarte extends Div {

    private final Span info = new Span();
    private final Div aktionen = new Div();

    public RegalKarte(Regal regal) {
        addClassName("regal-karte");

        // die ersten drei Cover (nach Titel sortiert) als Vorschau
        Div coverReihe = new Div();
        coverReihe.addClassName("regal-karte-cover-reihe");
        regal.getEintraege().stream()
                .map(Bibliothekseintrag::getBuch)
                .sorted(Comparator.comparing(Buch::getTitel))
                .limit(3) // nur die ersten drei Bücher werden angezeigt
                .forEach(buch -> {
                    Image cover = new Image(BuchKarte.coverAdresse(buch), "Cover von " + buch.getTitel());
                    cover.getElement().addEventListener("error", event -> cover.setSrc(BuchKarte.PLATZHALTER_COVER));
                    coverReihe.add(cover);
                });
        if (regal.getEintraege().isEmpty()) { // leeres Regal: Hinweis statt Cover
            Span leer = new Span("Noch keine Bücher");
            leer.addClassName("regal-karte-leer");
            coverReihe.add(leer);
        }

        // der Name ist ein Link auf die Detailseite des Regals
        RouterLink name = new RouterLink(regal.getName(), RegalDetailView.class,
                new RouteParameters("regalId", String.valueOf(regal.getId())));
        name.addClassName("regal-karte-name");

        Span beschreibung = new Span(regal.getBeschreibung() != null ? regal.getBeschreibung() : "");
        beschreibung.addClassName("regal-karte-beschreibung");

        // untere Zeile wie bei der BuchKarte, deshalb dieselben CSS-Klassen
        info.addClassName("buch-karte-info");
        aktionen.addClassName("buch-karte-aktionen");
        Div fuss = new Div(info, aktionen);
        fuss.addClassName("buch-karte-fuss");

        add(coverReihe, name, beschreibung, fuss);
    }

    public void setInfo(String text) {
        info.setText(text);
    }

    public void addAktion(Component... komponenten) {
        aktionen.add(komponenten);
    }
}