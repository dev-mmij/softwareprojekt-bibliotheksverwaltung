package com.softwareprojekt.gruppe8.common.views;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;

import java.util.Objects;
import java.util.function.IntConsumer;

/**
 * Einheitliche, wiederverwendbare Seitennavigation im Readly-Design.
 * Die aufrufende Ansicht lädt die Daten; diese Komponente kennt keine Fachlogik.
 *
 * @author Daniil Ovetckii
 */
@StyleSheet("context://styles/seitennavigation.css")
public final class ReadlySeitennavigation extends HorizontalLayout {

    private static final int SPRUNGWEITE = 5;
    private final IntConsumer wechseln;
    private int seite;
    private int seiten;
    private final Button erste = erstelleButton("«", "Erste Seite", () -> geheZu(0));
    private final Button minusFuenf = erstelleButton("−5", "Fünf Seiten zurück", () -> geheZu((long) seite - SPRUNGWEITE));
    private final Button zurueck = erstelleButton("‹ Zurück", "Vorherige Seite", () -> geheZu((long) seite - 1));
    private final Span aktuelleSeite = new Span();
    private final Span gesamtSeiten = new Span();
    private final Span hinweis = new Span();
    private final Button weiter = erstelleButton("Weiter ›", "Nächste Seite", () -> geheZu((long) seite + 1));
    private final Button plusFuenf = erstelleButton("+5", "Fünf Seiten weiter", () -> geheZu((long) seite + SPRUNGWEITE));
    private final Button letzte = erstelleButton("»", "Letzte Seite", () -> geheZu((long) seiten - 1));

    // Initialisiert die Navigation. Der Empfänger erhält einen nullbasierten Seitenindex.
    public ReadlySeitennavigation(IntConsumer wechseln) {
        this.wechseln = Objects.requireNonNull(wechseln);
        setWidthFull();
        setPadding(false);
        setSpacing(false);
        setAlignItems(Alignment.CENTER);
        setJustifyContentMode(JustifyContentMode.CENTER);
        addClassName("readly-seitennavigation");
        getElement().setAttribute("role", "navigation");
        getElement().setAttribute("aria-label", "Seitennavigation");
        aktuelleSeite.getElement().setAttribute("aria-current", "page");
        aktuelleSeite.addClassName("readly-seitennavigation-aktuelle-seite");
        gesamtSeiten.addClassName("readly-seitennavigation-gesamt-seiten");
        hinweis.addClassName("readly-seitennavigation-hinweis");
        hinweis.setVisible(false);
        HorizontalLayout stand = new HorizontalLayout(aktuelleSeite, gesamtSeiten, hinweis);
        stand.setSpacing(false);
        stand.setPadding(false);
        stand.setAlignItems(Alignment.CENTER);
        stand.addClassName("readly-seitennavigation-stand");
        stand.getElement().setAttribute("aria-live", "polite");
        add(erste, minusFuenf, zurueck, stand, weiter, plusFuenf, letzte);
        aktualisiere(0, 0);
    }

    // Erstellt eine Navigation für Ansichten, die bei jedem Seitenwechsel neu aufgebaut werden.
    public static ReadlySeitennavigation erstelle(int seite, int seiten, IntConsumer wechseln) {
        ReadlySeitennavigation navigation = new ReadlySeitennavigation(wechseln);
        navigation.aktualisiere(seite, seiten);
        return navigation;
    }

    // Aktualisiert den Seitenstand und sperrt nicht verfügbare Sprünge.
    public void aktualisiere(int seite, int seiten) {
        this.seiten = Math.max(0, seiten);
        this.seite = begrenzeSeite(seite, this.seiten);
        setVisible(this.seiten > 0);
        aktuelleSeite.setText(String.valueOf(this.seite + 1));
        aktuelleSeite.getElement().setAttribute("aria-label", "Seite " + (this.seite + 1));
        gesamtSeiten.setText("/ " + this.seiten);
        aktuelleSeite.setVisible(true);
        gesamtSeiten.setVisible(true);
        hinweis.setVisible(false);
        boolean vieleSeiten = this.seiten > SPRUNGWEITE;
        erste.setVisible(vieleSeiten);
        letzte.setVisible(vieleSeiten);
        minusFuenf.setVisible(vieleSeiten);
        plusFuenf.setVisible(vieleSeiten);
        boolean vorher = this.seiten > 0 && this.seite > 0;
        boolean nachher = this.seiten > 0 && this.seite < this.seiten - 1;
        erste.setEnabled(vorher);
        minusFuenf.setEnabled(vorher);
        zurueck.setEnabled(vorher);
        weiter.setEnabled(nachher);
        plusFuenf.setEnabled(nachher);
        letzte.setEnabled(nachher);
    }

    /**
     * Zeigt statt des Seitenstands einen Hinweis bei leerer Liste oder Ladefehler.
     * Die Schaltflächen bleiben gesperrt; aktualisiere stellt den Seitenstand wieder her.
     *
     * @param text anzuzeigender Hinweistext
     */
    public void zeigeHinweis(String text) {
        aktualisiere(0, 0);
        aktuelleSeite.setVisible(false);
        gesamtSeiten.setVisible(false);
        hinweis.setText(text);
        hinweis.setVisible(true);
        setVisible(true);
    }

    // Begrenzt auch große Sprünge auf einen vorhandenen Seitenindex.
    static int begrenzeSeite(long ziel, int seiten) {
        return (int) Math.max(0L, Math.min(ziel, Math.max(0L, (long) seiten - 1)));
    }

    // Löst nur einen gültigen Wechsel aus; die aufrufende Ansicht lädt die Zielseite.
    private void geheZu(long ziel) {
        int zielseite = begrenzeSeite(ziel, seiten);
        if (seiten > 0 && zielseite != seite) wechseln.accept(zielseite);
    }

    // Erstellt eine kompakte Schaltfläche im Readly-Design mit zugänglicher Beschriftung.
    private static Button erstelleButton(String text, String beschreibung, Runnable aktion) {
        Button button = new Button(text, event -> aktion.run());
        button.getElement().setAttribute("aria-label", beschreibung);
        button.getElement().setAttribute("title", beschreibung);
        button.addClassName("readly-seitennavigation-button");
        return button;
    }
}
