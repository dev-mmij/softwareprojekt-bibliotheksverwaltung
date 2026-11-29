package com.softwareprojekt.gruppe8.tagebuch.views;

import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.softwareprojekt.gruppe8.tagebuch.service.LesestatistikService;
import com.softwareprojekt.gruppe8.tagebuch.service.LesestatistikService.Lesestatistik;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;

import java.util.Locale;

@Route(value = "lesestatistik", layout = MainLayout.class)
@Menu(title = "Meine Lesestatistik", order = 215)
@PermitAll
public class LesestatistikView extends VerticalLayout {

    private final LesestatistikService lesestatistikService;
    private final AuthenticatedUser authenticatedUser;
    private final VerticalLayout inhalt = new VerticalLayout();

    // KONSTRUKTOR
    public LesestatistikView(LesestatistikService lesestatistikService,
                             AuthenticatedUser authenticatedUser) {
        this.lesestatistikService = lesestatistikService;
        this.authenticatedUser = authenticatedUser;

        setWidthFull();
        setMaxWidth("1100px");
        setPadding(true);
        setSpacing(true);
        getStyle().set("margin", "0 auto");

        H1 titel = new H1("Meine Lesestatistik");
        titel.getStyle().set("font-family", "var(--readly-schrift-ueberschrift)")
                .set("color", "var(--readly-text)");
        Paragraph beschreibung = new Paragraph(
                "Deine Lesestatistik – unabhängig von Lesechallenges.");
        beschreibung.getStyle().set("color", "var(--readly-text-sekundaer)");

        inhalt.setWidthFull();
        inhalt.setPadding(false);
        Button aktualisieren = new Button("Aktualisieren", event -> ladeStatistik());
        aktualisieren.getStyle().set("color", "var(--readly-primaer)");
        add(titel, beschreibung, aktualisieren, inhalt);
        ladeStatistik();
    }

    // PERSÖNLICHE STATISTIK LADEN UND ANZEIGEN
    private void ladeStatistik() {
        inhalt.removeAll();
        User benutzer = authenticatedUser.get().orElse(null);
        if (benutzer == null || benutzer.getId() == null) {
            inhalt.add(new Paragraph("Bitte melde dich an."));
            return;
        }

        try {
            Lesestatistik statistik = lesestatistikService.berechneStatistik(benutzer);
            inhalt.add(erstelleJahreskarte(statistik.jahr(), statistik.gelesenImJahr(),
                    statistik.geplant(), statistik.aktuell()));
            inhalt.add(erstelleKennzahlen(statistik.gelesenImMonat(),
                    statistik.seitenImMonat(), statistik.seitenProKalendertag()));
            inhalt.add(erstelleMonatsdiagramm(statistik.jahr(), statistik.buecherProMonat()));
        } catch (RuntimeException exception) {
            inhalt.add(new Paragraph("Lesestatistik konnte nicht geladen werden."));
        }
    }

    // JAHRESÜBERSICHT MIT DREI RINGEN
    private Div erstelleJahreskarte(int jahr, int gelesen, int geplant, int aktuell) {
        Div karte = erstelleKarte();
        karte.add(new H3("Jahresübersicht " + jahr));

        // Die Ringe vergleichen Buchanzahlen, nicht ein unbekanntes Leseziel.
        int maximum = Math.max(1, Math.max(gelesen, Math.max(geplant, aktuell)));
        double[] umfange = {628.3, 477.5, 326.7};
        int[] radien = {100, 76, 52};
        int[] werte = {gelesen, geplant, aktuell};
        String[] farben = {"#C8963E", "#7A2E3A", "#719EAA"};
        StringBuilder svg = new StringBuilder("<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 240 240' role='img' aria-label='Bücherübersicht' style='width:100%;height:auto'>");
        for (int i = 0; i < 3; i++) {
            double laenge = umfange[i] * werte[i] / maximum;
            svg.append(String.format(Locale.ROOT,
                    "<circle cx='120' cy='120' r='%d' fill='none' stroke='%s' stroke-opacity='.20' stroke-width='13'/>"
                            + "<circle cx='120' cy='120' r='%d' fill='none' stroke='%s' stroke-width='13' stroke-dasharray='%.1f %.1f' transform='rotate(-90 120 120)'/>",
                    radien[i], farben[i], radien[i], farben[i], laenge, umfange[i]));
        }
        svg.append("<text x='120' y='126' text-anchor='middle' fill='#6E625A' font-size='16'>Bücher</text></svg>");

        Div diagramm = new Div();
        diagramm.setWidth("260px");
        diagramm.setMaxWidth("100%");
        diagramm.getElement().setProperty("innerHTML", svg.toString());

        VerticalLayout werteBereich = new VerticalLayout();
        werteBereich.setPadding(false);
        werteBereich.add(erstelleWert("Gelesen in diesem Jahr", gelesen, farben[0]),
                erstelleWert("Geplant", geplant, farben[1]),
                erstelleWert("Aktuell in Lektüre", aktuell, farben[2]));
        HorizontalLayout zeile = new HorizontalLayout(diagramm, werteBereich);
        zeile.setWidthFull();
        zeile.setAlignItems(Alignment.CENTER);
        zeile.getStyle().set("flex-wrap", "wrap");
        zeile.setFlexGrow(1, werteBereich);
        karte.add(zeile);
        karte.add(new Paragraph("Die Ringe zeigen relative Buchanzahlen, kein Challenge-Ziel. Bücher auf der Wunschliste werden hier nicht mit Bibliotheksbüchern vermischt."));
        return karte;
    }

    // MONATLICHE KENNZAHLEN OHNE CHALLENGE-ZIEL
    private HorizontalLayout erstelleKennzahlen(int buecher, int seiten, double tempo) {
        HorizontalLayout zeile = new HorizontalLayout();
        zeile.setWidthFull();
        zeile.getStyle().set("flex-wrap", "wrap");
        Div gelesen = erstelleKennzahl("Gelesen diesen Monat", buecher + " Bücher");
        Div seitenKarte = erstelleKennzahl("Seiten diesen Monat", seiten + " Seiten");
        Div durchschnitt = erstelleKennzahl("Lesetempo diesen Monat",
                String.format(Locale.GERMAN, "%.1f Seiten/Tag", tempo));
        zeile.add(gelesen, seitenKarte, durchschnitt);
        zeile.setFlexGrow(1, gelesen, seitenKarte, durchschnitt);
        return zeile;
    }

    // MONATSDIAGRAMM DER IM KALENDERJAHR ABGESCHLOSSENEN BÜCHER
    private Div erstelleMonatsdiagramm(int jahr, int[] werte) {
        Div karte = erstelleKarte();
        karte.add(new H3("Gelesene Bücher pro Monat · " + jahr));
        String[] namen = {"Jan", "Feb", "Mär", "Apr", "Mai", "Jun",
                "Jul", "Aug", "Sep", "Okt", "Nov", "Dez"};
        int maximum = 1;
        for (int wert : werte) maximum = Math.max(maximum, wert);
        HorizontalLayout monate = new HorizontalLayout();
        monate.setWidthFull();
        monate.setSpacing(false);
        for (int i = 0; i < 12; i++) {
            VerticalLayout spalte = new VerticalLayout();
            spalte.setPadding(false);
            spalte.setSpacing(false);
            spalte.setAlignItems(Alignment.CENTER);
            Div balkenBereich = new Div();
            balkenBereich.getStyle().set("height", "120px")
                    .set("width", "100%")
                    .set("display", "flex")
                    .set("flex-direction", "column")
                    .set("justify-content", "flex-end")
                    .set("align-items", "center");
            Span zahl = new Span(String.valueOf(werte[i]));
            zahl.getStyle().set("font-size", "0.75rem");
            Div balken = new Div();
            balken.setWidth("48%");
            balken.setHeight(Math.max(2, 85 * werte[i] / maximum) + "px");
            balken.getStyle().set("background", "var(--readly-primaer)")
                    .set("border-radius", "4px 4px 0 0");
            balkenBereich.add(zahl, balken);
            Span name = new Span(namen[i]);
            name.getStyle().set("font-size", "0.75rem");
            spalte.add(balkenBereich, name);
            monate.add(spalte);
            monate.setFlexGrow(1, spalte);
        }
        karte.add(monate);
        return karte;
    }

    private Div erstelleWert(String name, int wert, String farbe) {
        Div container = new Div();
        Span zahl = new Span(String.valueOf(wert));
        zahl.getStyle().set("display", "block").set("font-size", "2rem")
                .set("font-weight", "600").set("color", farbe);
        Span label = new Span(name);
        label.getStyle().set("display", "block")
                .set("color", "var(--readly-text-sekundaer)");
        container.add(zahl, label);
        return container;
    }

    private Div erstelleKennzahl(String name, String wert) {
        Div karte = erstelleKarte();
        karte.getStyle().set("flex", "1 1 220px");
        Span zahl = new Span(wert);
        zahl.getStyle().set("display", "block").set("font-size", "1.5rem")
                .set("text-align", "center");
        Span label = new Span(name);
        label.getStyle().set("display", "block").set("text-align", "center")
                .set("color", "var(--readly-text-sekundaer)");
        karte.add(zahl, label);
        return karte;
    }

    private Div erstelleKarte() {
        Div karte = new Div();
        karte.setWidthFull();
        karte.getStyle().set("background", "var(--readly-flaeche)")
                .set("border", "1px solid var(--readly-rahmen)")
                .set("border-radius", "16px")
                .set("padding", "24px")
                .set("box-sizing", "border-box");
        return karte;
    }
}