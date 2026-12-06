//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.views;

import com.softwareprojekt.gruppe8.common.views.MainLayout;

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

// Nur für angemeldete Benutzer und Administratoren
@Route(value = "meine-erfolge", layout = MainLayout.class)
//@Menu(title = "Meine Erfolge", order = 230)
@PermitAll
public class MeineErfolgeView extends VerticalLayout {

    // Initialisiert die Ansicht der persönlichen Erfolge.
    public MeineErfolgeView() {

        VerticalLayout seitenContainer = erstelleSeitenContainer();


        H1 titel = new H1("Meine Erfolge");

        titel.getStyle()
                .set("font-family",
                        "var(--readly-schrift-ueberschrift)")
                .set("color", "var(--readly-text)")
                .set("margin", "0");

        Paragraph beschreibung = new Paragraph(
                "Entdecke deine gesammelten Punkte, " +
                        "Abzeichen und erreichten Leseziele."
        );

        beschreibung.getStyle()
                .set("color", "var(--readly-text-sekundaer)")
                .set("margin", "0");

        seitenContainer.add(titel, beschreibung);

        //Punkte und Abzeichen

        HorizontalLayout kennzahlen =
                new HorizontalLayout();

        kennzahlen.setWidthFull();
        kennzahlen.setSpacing(true);

        Div punkte = erstelleKennzahl(
                "Gesamtpunkte",
                "—",
                "★"
        );

        Div abzeichen = erstelleKennzahl(
                "Gesammelte Abzeichen",
                "—",
                "◆"
        );

        kennzahlen.add(punkte, abzeichen);
        konfiguriereKennzahlen(kennzahlen);

        seitenContainer.add(kennzahlen);

// Abzeichen-Bereich

        H3 abzeichenTitel = new H3("Meine Abzeichen");

        abzeichenTitel.getStyle()
                .set("font-family",
                        "var(--readly-schrift-ueberschrift)");

        seitenContainer.add(abzeichenTitel);

        Div abzeichenKarte = erstelleKarte();

        Paragraph keineAbzeichen = new Paragraph(
                "Noch keine Abzeichen vorhanden."
        );

        keineAbzeichen.getStyle()
                .set("color", "var(--readly-text-sekundaer)")
                .set("text-align", "center");

        abzeichenKarte.add(keineAbzeichen);

        seitenContainer.add(abzeichenKarte);

// Belohnungserlauf

        H3 verlaufTitel = new H3("Erhaltene Belohnungen");

        verlaufTitel.getStyle()
                .set("font-family",
                        "var(--readly-schrift-ueberschrift)");

        seitenContainer.add(verlaufTitel);

        Div verlaufKarte = erstelleKarte();

        Paragraph keinVerlauf = new Paragraph(
                "Noch keine Belohnungen vorhanden."
        );

        keinVerlauf.getStyle()
                .set("color", "var(--readly-text-sekundaer)")
                .set("text-align", "center");

        verlaufKarte.add(keinVerlauf);

        seitenContainer.add(verlaufKarte);
    }

    // Erstellt eine Kennzahl mit Symbol und Beschriftung.
    private Div erstelleKennzahl(
            String bezeichnung,
            String wert,
            String symbol) {

        Div karte = erstelleKarte();

        karte.getStyle().set("flex", "1");

        Span icon = new Span(symbol);

        icon.getStyle()
                .set("display", "block")
                .set("font-size", "1.8rem")
                .set("color", "var(--readly-akzent)")
                .set("text-align", "center");

        Span zahl = new Span(wert);

        zahl.getStyle()
                .set("display", "block")
                .set("font-size", "2.5rem")
                .set("font-weight", "600")
                .set("color", "var(--readly-text)")
                .set("text-align", "center");

        Span label = new Span(bezeichnung);

        label.getStyle()
                .set("display", "block")
                .set("text-align", "center")
                .set("color",
                        "var(--readly-text-sekundaer)");

        karte.add(icon, zahl, label);

        return karte;
    }


    // Erstellt eine Karte im Readly-Design.
    private Div erstelleKarte() {

        Div karte = new Div();
        karte.setWidthFull();

        karte.getStyle()
                .set("background", "var(--readly-flaeche)")
                .set("border",
                        "1px solid var(--readly-rahmen)")
                .set("border-radius", "16px")
                .set("padding", "24px")
                .set("box-sizing", "border-box");

        return karte;
    }

    // Erstellt den zentrierten, responsiven Seitencontainer.
    private VerticalLayout erstelleSeitenContainer() {
        setWidthFull();
        setPadding(false);
        setSpacing(false);
        getStyle().set("min-width", "0").set("box-sizing", "border-box");

        VerticalLayout container = new VerticalLayout();
        container.setWidthFull();
        container.setMaxWidth("1100px");
        container.setPadding(true);
        container.setSpacing(true);
        container.getStyle()
                .set("margin", "0 auto")
                .set("min-width", "0")
                .set("box-sizing", "border-box")
                .set("overflow-wrap", "anywhere");
        add(container);
        return container;
    }
    // Ordnet Kennzahlen bei wenig Platz automatisch untereinander an.
    private void konfiguriereKennzahlen(HorizontalLayout zeile) {
        zeile.setWidthFull();
        zeile.getStyle().set("flex-wrap", "wrap").set("min-width", "0");
        zeile.getChildren().forEach(komponente -> komponente.getElement().getStyle()
                .set("flex", "1 1 200px")
                .set("min-width", "0")
                .set("max-width", "100%"));
    }
}
