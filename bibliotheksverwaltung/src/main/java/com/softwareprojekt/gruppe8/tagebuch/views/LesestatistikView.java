//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.views;

import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.softwareprojekt.gruppe8.tagebuch.service.LesestatistikService;
import com.softwareprojekt.gruppe8.tagebuch.service.LesestatistikService.Lesestatistik;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;

import java.util.Locale;
import java.time.Month;
import java.time.format.TextStyle;
import com.vaadin.flow.component.select.Select;

@Route(value = "lesestatistik", layout = MainLayout.class)
@PermitAll
@StyleSheet("context://styles/tagebuch/tagebuch-common.css")
@StyleSheet("context://styles/tagebuch/lesestatistik.css")
public class LesestatistikView extends VerticalLayout implements com.vaadin.flow.router.BeforeEnterObserver {

    private final LesestatistikService lesestatistikService;
    private final AuthenticatedUser authenticatedUser;
    private final VerticalLayout inhalt = new VerticalLayout();

    private boolean monatsansicht = false;
    private Month ausgewaehlterMonat = java.time.LocalDate.now().getMonth();

    // Initialisiert die Ansicht der Lesestatistik
    public LesestatistikView(LesestatistikService lesestatistikService,
                             AuthenticatedUser authenticatedUser) {
        this.lesestatistikService = lesestatistikService;
        this.authenticatedUser = authenticatedUser;

        VerticalLayout seitenContainer = ReadlyUi.erstelleSeitenContainer(this, "lesestatistik");


        inhalt.setWidthFull();
        inhalt.setPadding(false);
        seitenContainer.add(inhalt);
    }

    // Aktualisiert die Statistik bei jeder Navigation.
    @Override
    public void beforeEnter(com.vaadin.flow.router.BeforeEnterEvent event) {
        ladeStatistik();
    }

    // Lädt und zeigt die persönliche Lesestatistik
    void ladeStatistik() {
        inhalt.removeAll();
        User benutzer = authenticatedUser.get().orElse(null);
        if (benutzer == null || benutzer.getId() == null) {
            inhalt.add(new Paragraph("Bitte melde dich an."));
            return;
        }

        try {
            // Verhindert eine ungültige Monatsauswahl beim Jahreswechsel.
            Month aktuellerMonat = java.time.LocalDate.now().getMonth();
            if (ausgewaehlterMonat.getValue() > aktuellerMonat.getValue()) {
                ausgewaehlterMonat = aktuellerMonat;
            }
            Lesestatistik statistik = lesestatistikService.berechneStatistik(
                    benutzer, monatsansicht ? ausgewaehlterMonat : null);
            inhalt.add(erstelleUebersicht(statistik));
            inhalt.add(erstelleKennzahlen(statistik));
            inhalt.add(erstelleLeseserie(statistik));
        } catch (RuntimeException exception) {
            inhalt.add(new Paragraph("Lesestatistik konnte nicht geladen werden."));
        }
    }

    // Ermöglicht den Wechsel zwischen Jahres- und Monatsübersicht.
    private Div erstelleUebersicht(Lesestatistik statistik) {
        Div bereich = new Div();
        bereich.setWidthFull();
        Select<String> ansicht = new Select<>();
        ansicht.setItems("Jahresübersicht", "Monatsübersicht");
        ansicht.setValue(monatsansicht ? "Monatsübersicht" : "Jahresübersicht");
        Select<Month> monat = new Select<>();
        monat.setItems(java.util.Arrays.asList(Month.values()).subList(0, java.time.LocalDate.now().getMonthValue()));
        monat.setItemLabelGenerator(wert -> wert.getDisplayName(TextStyle.FULL, Locale.GERMAN));
        monat.setValue(ausgewaehlterMonat);
        monat.setVisible(monatsansicht);
        Button aktualisierenButton = new Button("Aktualisieren", event -> ladeStatistik());
        aktualisierenButton.addClassName("lesestatistik-aktualisieren-button");
        HorizontalLayout auswahl = new HorizontalLayout(ansicht, monat, aktualisierenButton);
        auswahl.setAlignItems(Alignment.CENTER);
        auswahl.setWidthFull();
        auswahl.addClassName("lesestatistik-auswahl");
        Div diagramm = new Div();
        diagramm.setWidthFull();
        Runnable aktualisieren = () -> {
            diagramm.removeAll();
            monat.setVisible(monatsansicht);
            String titel = monatsansicht
                    ? "Monatsübersicht " + ausgewaehlterMonat.getDisplayName(TextStyle.FULL, Locale.GERMAN) + " " + statistik.jahr()
                    : "Jahresübersicht " + statistik.jahr();
            int gelesen = monatsansicht ? statistik.buecherProMonat()[ausgewaehlterMonat.getValue() - 1] : statistik.gelesenImJahr();
            diagramm.add(erstelleJahreskarte(titel, monatsansicht ? "Gelesen im ausgewählten Monat" : "Gelesen in diesem Jahr",
                    gelesen, statistik.geplant(), statistik.aktuell()));
        };
        ansicht.addValueChangeListener(event -> {
            monatsansicht = "Monatsübersicht".equals(event.getValue());
            ladeStatistik();
        });
        monat.addValueChangeListener(event -> {
            if (event.getValue() != null) {
                ausgewaehlterMonat = event.getValue();
                ladeStatistik();
            }
        });
        bereich.add(auswahl, diagramm);
        aktualisieren.run();
        return bereich;
    }

    // Erstellt die Jahresübersicht mit drei Ringen
    private Div erstelleJahreskarte(String titel, String gelesenLabel, int gelesen, int geplant, int aktuell) {
        Div karte = ReadlyUi.erstelleKarte("lesestatistik-karte", true);
        karte.add(new H3(titel));

        // Die Ringe vergleichen Buchanzahlen, nicht ein unbekanntes Leseziel.
        int maximum = Math.max(1, Math.max(gelesen, Math.max(geplant, aktuell)));
        double[] umfange = {628.3, 477.5, 326.7};
        int[] radien = {100, 76, 52};
        int[] werte = {gelesen, geplant, aktuell};
        String[] kategorien = {"lesestatistik-ring-gelesen", "lesestatistik-ring-geplant", "lesestatistik-ring-aktuell"};
        StringBuilder svg = new StringBuilder("<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 240 240' role='img' aria-label='Bücherübersicht' class='lesestatistik-ringe'>");
        for (int i = 0; i < 3; i++) {
            double laenge = umfange[i] * werte[i] / maximum;
            svg.append(String.format(Locale.ROOT,
                    "<circle cx='120' cy='120' r='%d' class='lesestatistik-ring-spur %s'/>"
                            + "<circle cx='120' cy='120' r='%d' class='lesestatistik-ring-wert %s' stroke-dasharray='%.1f %.1f' transform='rotate(-90 120 120)'/>",
                    radien[i], kategorien[i], radien[i], kategorien[i], laenge, umfange[i]));
        }
        svg.append("<text x='120' y='126' class='lesestatistik-ring-text'>Bücher</text></svg>");

        Div diagramm = new Div();
        diagramm.addClassName("lesestatistik-diagramm");
        diagramm.getElement().setProperty("innerHTML", svg.toString());

        HorizontalLayout werteBereich = new HorizontalLayout(
                erstelleWert(gelesenLabel, gelesen, kategorien[0]),
                erstelleWert("Geplant (aktuell)", geplant, kategorien[1]),
                erstelleWert("Aktuell in Lektüre", aktuell, kategorien[2]));
        werteBereich.setWidthFull();
        werteBereich.setJustifyContentMode(JustifyContentMode.CENTER);
        werteBereich.addClassName("lesestatistik-werte-bereich");
        VerticalLayout zeile = new VerticalLayout(diagramm, werteBereich);
        zeile.setWidthFull();
        zeile.setPadding(false);
        zeile.setAlignItems(Alignment.CENTER);
        karte.add(zeile);
        return karte;
    }

    // Erstellt die monatlichen Kennzahlen
    private HorizontalLayout erstelleKennzahlen(Lesestatistik s) {
        HorizontalLayout zeile = new HorizontalLayout();
        String monat = monatsansicht
                ? ausgewaehlterMonat.getDisplayName(TextStyle.FULL, Locale.GERMAN)
                : java.time.LocalDate.now().getMonth().getDisplayName(TextStyle.FULL, Locale.GERMAN);
        zeile.add(erstelleKennzahl("Gelesen im " + monat, s.gelesenImMonat() + " Bücher"),
                erstelleKennzahl("Seiten im " + monat, s.seitenImMonat() + " Seiten"),
                erstelleKennzahl("Ø Seiten pro Kalendertag", String.format(Locale.GERMAN, "%.1f", s.seitenProKalendertag())));
        ReadlyUi.konfiguriereKennzahlen(zeile, "lesestatistik");
        return zeile;
    }

    // Zeigt die aktuelle Leseserie und den nächsten Meilenstein.
    private Div erstelleLeseserie(Lesestatistik s) {
        Div karte = ReadlyUi.erstelleKarte("lesestatistik-karte", true);
        var serie = s.leseserie();
        karte.add(new H3("Meine Leseserie"));
        HorizontalLayout werte = new HorizontalLayout(erstelleKennzahl("Aktuelle Leseserie", "🔥 " + formatiereTage(serie.aktuell())),
                erstelleKennzahl("Längste Leseserie", formatiereTage(serie.laengste())));
        ReadlyUi.konfiguriereKennzahlen(werte, "lesestatistik");
        karte.add(werte);
        Div woche = new Div();
        woche.addClassName("lesestatistik-woche");
        java.time.LocalDate heute = java.time.LocalDate.now();
        java.time.LocalDate montag = heute.minusDays(heute.getDayOfWeek().getValue() - 1);
        String[] namen = {"Mo", "Di", "Mi", "Do", "Fr", "Sa", "So"};
        for (int i = 0; i < 7; i++) {
            Div tag = new Div(new Span(namen[i]), new Div(new Span(serie.lesetage().contains(montag.plusDays(i)) ? "✓" : "–")));
            woche.add(tag);
        }
        karte.add(woche);
        if (serie.naechste() != null) {
            var stufe = serie.naechste();
            karte.add(new Paragraph("Nächstes Abzeichen: " + stufe.symbol() + " " + stufe.name()),
                    new Paragraph(Math.max(0, stufe.tage() - serie.aktuell()) + " Tage bis zur nächsten Belohnung"));
            com.vaadin.flow.component.progressbar.ProgressBar balken = new com.vaadin.flow.component.progressbar.ProgressBar();
            balken.setValue(Math.min(1.0, (double) serie.aktuell() / stufe.tage()));
            karte.add(balken);
        } else karte.add(new Paragraph("Alle Leseserie-Abzeichen freigeschaltet!"));
        com.vaadin.flow.router.RouterLink erfolgeLink = new com.vaadin.flow.router.RouterLink("Meine Erfolge", ChallengeView.class);
        erfolgeLink.setQueryParameters(com.vaadin.flow.router.QueryParameters.simple(java.util.Map.of("tab", "erfolge")));
        karte.add(erfolgeLink);
        return karte;
    }

    // Formatiert die Anzahl der Tage grammatikalisch korrekt.
    private String formatiereTage(int tage) {
        return tage + (tage == 1 ? " Tag" : " Tage");
    }

    // Erstellt eine farbige Anzeige für einen Zahlenwert
    private Div erstelleWert(String name, int wert, String kategorie) {
        Div container = new Div();
        Span zahl = new Span(String.valueOf(wert));
        zahl.addClassName("lesestatistik-diagrammwert");
        zahl.addClassName(kategorie);
        Span label = new Span(name);
        label.addClassName("lesestatistik-diagrammlegende");
        container.add(zahl, label);
        return container;
    }

    // Erstellt eine Karte für eine monatliche Kennzahl
    private Div erstelleKennzahl(String name, String wert) {
        Div karte = ReadlyUi.erstelleKarte("lesestatistik-karte", true);
        karte.addClassName("lesestatistik-kennzahl");
        Span zahl = new Span(wert);
        zahl.addClassName("lesestatistik-kennzahl-wert");
        Span label = new Span(name);
        label.addClassName("lesestatistik-kennzahl-label");
        karte.add(zahl, label);
        return karte;
    }
}
