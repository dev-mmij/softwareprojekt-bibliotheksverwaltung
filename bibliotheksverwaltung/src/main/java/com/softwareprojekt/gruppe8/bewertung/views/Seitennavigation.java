package com.softwareprojekt.gruppe8.bewertung.views;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import org.springframework.data.domain.Page;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;

/**
 * Wiederverwendbare, zentrierte Blätternavigation mit den Schaltflächen Zurück und Weiter
 * sowie der Anzeige der aktuellen Seite. Die View lädt die Seiten selbst
 * und meldet das Ergebnis über {@link #zeige(Page)} zurück.
 *
 * @author Moritz Rohla
 */
public class Seitennavigation extends Div {

    private final Button zurueck = new Button("Zurück");
    private final Button weiter = new Button("Weiter");
    private final Span seitenInfo = new Span();
    private int aktuelleSeite = 0;

    public Seitennavigation(IntConsumer seiteLaden) {
        getStyle().set("display", "flex").set("align-items", "center")
                .set("justify-content", "center").set("flex-wrap", "wrap").set("gap", "12px");
        zurueck.addClickListener(event -> seiteLaden.accept(Math.max(0, aktuelleSeite - 1)));
        weiter.addClickListener(event -> seiteLaden.accept(aktuelleSeite + 1));
        seitenInfo.getStyle().set("color", "var(--readly-text-sekundaer, #626262)")
                .set("font-size", "0.85rem");
        seitenInfo.getElement().setAttribute("aria-live", "polite");
        add(zurueck, seitenInfo, weiter);
    }


    public void zeige(Page<?> ergebnis) {
        aktuelleSeite = ergebnis.getTotalElements() == 0 ? 0 : ergebnis.getNumber();
        zurueck.setEnabled(aktuelleSeite > 0);
        weiter.setEnabled(ergebnis.hasNext());
        seitenInfo.setText(ergebnis.getTotalPages() == 0 ? "Keine Einträge"
                : "Seite " + (aktuelleSeite + 1) + " von " + ergebnis.getTotalPages());
    }

    public void zeigeLadefehler() {
        zurueck.setEnabled(false);
        weiter.setEnabled(false);
        seitenInfo.setText("Laden fehlgeschlagen");
    }

    public int getAktuelleSeite() {
        return aktuelleSeite;
    }

    public static <T> Page<T> ladeGueltigeSeite(int seite, IntFunction<Page<T>> abfrage) {
        Page<T> ergebnis = abfrage.apply(seite);
        if (ergebnis.getTotalPages() > 0 && seite >= ergebnis.getTotalPages()) {
            ergebnis = abfrage.apply(ergebnis.getTotalPages() - 1);
        }
        return ergebnis;
    }
}