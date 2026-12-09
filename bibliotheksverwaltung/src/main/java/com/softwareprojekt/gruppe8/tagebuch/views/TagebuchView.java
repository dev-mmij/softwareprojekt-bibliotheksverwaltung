//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.views;

import com.softwareprojekt.gruppe8.bibliothek.entity.Bibliothekseintrag;
import com.softwareprojekt.gruppe8.bibliothek.entity.Lesestatus;
import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.softwareprojekt.gruppe8.tagebuch.service.TagebuchService;
import com.softwareprojekt.gruppe8.tagebuch.service.BelohnungService;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.softwareprojekt.gruppe8.tagebuch.service.LesestatistikService;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;


@Route(value = "tagebuch", layout = MainLayout.class)
@Menu(title = "Mein Lesetagebuch", order = 210)
@PermitAll
public class TagebuchView extends VerticalLayout implements com.vaadin.flow.router.BeforeEnterObserver {

    private final AuthenticatedUser authenticatedUser;
    private final TagebuchService tagebuchService;
    private final BelohnungService belohnungService;

    private final LesestatistikService lesestatistikService;
    private final Tab tagebuchTab = new Tab("Mein Lesetagebuch");
    private final Tab statistikTab = new Tab("Meine Lesestatistik");
    private final Tab kalenderTab = new Tab("Lesekalender");
    private final Tab archivTab = new Tab("Bücherarchiv");
    private final VerticalLayout inhalt = new VerticalLayout();
    private final VerticalLayout buchListe = new VerticalLayout();
    private final Span heuteGesamt = new Span("—");
    private final Span aktiveBuecher = new Span("—");

    // Initialisiert die Ansicht mit Tagebuch, Statistik, Kalender und Archiv.
    public TagebuchView(
            AuthenticatedUser authenticatedUser,
            TagebuchService tagebuchService,
            LesestatistikService lesestatistikService, BelohnungService belohnungService) {

        this.authenticatedUser = authenticatedUser;
        this.tagebuchService = tagebuchService;
        this.lesestatistikService = lesestatistikService;
        this.belohnungService = belohnungService;

        VerticalLayout seitenContainer = erstelleSeitenContainer();

        H1 titel = new H1("Mein Lesetagebuch");
        titel.getStyle()
                .set("font-family", "var(--readly-schrift-ueberschrift)")
                .set("color", "var(--readly-text)")
                .set("margin-bottom", "0");

        Paragraph beschreibung = new Paragraph(
                "Verfolge deinen Lesefortschritt für jedes Buch.");
        beschreibung.getStyle()
                .set("color", "var(--readly-text-sekundaer)")
                .set("margin-top", "0");

        Tabs tabs = new Tabs(tagebuchTab, statistikTab, kalenderTab, archivTab);
        tabs.setWidthFull();
        tabs.addSelectedChangeListener(event -> ladeAktivenTab());
        inhalt.setWidthFull();
        inhalt.setPadding(false);
        // Zeigt die Überschrift mit Beschreibung links am Seitenanfang.
        VerticalLayout kopf = new VerticalLayout(titel, beschreibung);
        kopf.setWidthFull();
        kopf.setPadding(true);
        kopf.setSpacing(true);
        kopf.setAlignItems(Alignment.START);
        kopf.getStyle().set("padding-bottom", "0").set("text-align", "left")
                .set("box-sizing", "border-box");
        addComponentAtIndex(0, kopf);
        seitenContainer.add(tabs, inhalt);
    }

    // Lädt die persönlichen Daten bei jeder Navigation erneut.
    @Override
    public void beforeEnter(com.vaadin.flow.router.BeforeEnterEvent event) {
        ladeAktivenTab();
    }

    // Lädt den Inhalt des ausgewählten Tabs.
    private void ladeAktivenTab() {
        inhalt.removeAll();
        buchListe.removeAll();
        heuteGesamt.setText("—");
        aktiveBuecher.setText("—");
        User benutzer = authenticatedUser.get().orElse(null);
        if (benutzer == null) return;
        if (statistikTab.isSelected()) {
            LesestatistikView statistik = new LesestatistikView(lesestatistikService, authenticatedUser);
            statistik.ladeStatistik();
            inhalt.add(statistik);
        } else if (kalenderTab.isSelected()) {
            inhalt.add(new LesekalenderView(tagebuchService, authenticatedUser, belohnungService));
        } else if (archivTab.isSelected()) {
            inhalt.add(new BuecherarchivView(tagebuchService, authenticatedUser));
        } else {
            zeigeTagebuch(benutzer);
        }
    }

    // Erstellt die Übersicht des Lesetagebuchs.
    private void zeigeTagebuch(User benutzer) {
        H2 bereichTitel = new H2("Aktuell lese ich");
        bereichTitel.getStyle()
                .set("font-family", "var(--readly-schrift-ueberschrift)");

        buchListe.setWidthFull();
        buchListe.setPadding(false);
        buchListe.setSpacing(true);

        Div tagesKarte = erstelleStatistikKarte("Heute insgesamt", heuteGesamt, "Seiten");
        Div buecherKarte = erstelleStatistikKarte("Aktive Bücher", aktiveBuecher, "Bücher");
        HorizontalLayout statistik = new HorizontalLayout(tagesKarte, buecherKarte);
        statistik.setWidthFull();
        konfiguriereKennzahlen(statistik);

        inhalt.add(bereichTitel, buchListe, statistik);
        ladeTagebuch(benutzer);
    }

    // Lädt aktive Bücher und die Tagesstatistik.
    private void ladeTagebuch(User benutzer) {
        Long benutzerId = benutzer.getId();
        if (benutzerId == null) {
            throw new IllegalStateException("Keine gültige Benutzer-ID vorhanden.");
        }

        buchListe.removeAll();

        // Nur Bücher mit dem Status LESE_ICH_GERADE anzeigen
        var uebersicht = tagebuchService.ladeUebersicht(benutzerId);

        int anzahl = 0;
        for (Bibliothekseintrag eintrag : uebersicht.buecher()) {
            Buch buch = eintrag.getBuch();
            if (buch == null || buch.getId() == null) {
                continue;
            }

            int geleseneSeiten = uebersicht.seitenProBuch().getOrDefault(buch.getId(), 0);
            buchListe.add(erstelleBuchKarte(buch, geleseneSeiten));
            anzahl++;
        }

        aktiveBuecher.setText(String.valueOf(anzahl));
        heuteGesamt.setText(String.valueOf(uebersicht.heuteGesamt()));

        if (anzahl == 0) {
            buchListe.add(new Paragraph(
                    "Du liest aktuell noch kein Buch. " +
                            "Wähle in Meine Bibliothek ein Buch mit dem Status 'Lese ich gerade'."));
        }
    }


    // Erstellt eine klickbare Buchkarte mit Lesefortschritt
    private Div erstelleBuchKarte(Buch buch, int geleseneSeiten) {
        Div karte = erstelleKarte();
        karte.getStyle().set("cursor", "pointer");

        String coverUrl = buch.getCoverUrl();
        Image cover = new Image(
                coverUrl == null || coverUrl.isBlank()
                        ? "/images/cover-placeholder.png" : coverUrl,
                "Buchcover: " + (buch.getTitel() == null ? "Ohne Titel" : buch.getTitel()));
        cover.getStyle()
                .set("background", "var(--readly-hintergrund)")
                .set("border-radius", "8px")
                .set("width", "70px")
                .set("height", "105px")
                .set("min-width", "70px")
                .set("flex-shrink", "0")
                .set("object-fit", "contain");
        cover.getElement().setAttribute("onerror",
                "this.onerror=null;this.src='/images/cover-placeholder.png';");

        VerticalLayout information = new VerticalLayout();
        information.setPadding(false);
        information.setSpacing(false);
        information.setWidthFull();
        information.getStyle().set("min-width", "0").set("flex", "1 1 180px");

        H2 buchTitel = new H2(buch.getTitel() == null ? "Ohne Titel" : buch.getTitel());
        buchTitel.getStyle()
                .set("margin", "0")
                .set("font-size", "1.25rem")
                .set("font-family", "var(--readly-schrift-ueberschrift)");

        Span status = new Span(Lesestatus.LESE_ICH_GERADE.getAnzeigename());
        status.getStyle()
                .set("color", "var(--readly-text-sekundaer)")
                .set("font-size", "14px");
        information.add(buchTitel, status);

        Integer gesamtseiten = buch.getSeitenzahl();
        if (gesamtseiten != null && gesamtseiten > 0) {
            int prozent = (int) Math.round(tagebuchService.berechneLesefortschritt(geleseneSeiten, gesamtseiten));
            information.add(
                    new Span(geleseneSeiten + " / " + gesamtseiten + " Seiten · " + prozent + " %"),
                    erstelleFortschrittsbalken(prozent));
        } else {
            information.add(new Span(geleseneSeiten + " Seiten dokumentiert"));
        }

        Span pfeil = new Span("Buchdetails ›");
        pfeil.getStyle()
                .set("font-size", "14px")
                .set("color", "var(--readly-primaer)");

        HorizontalLayout inhalt = new HorizontalLayout(cover, information, pfeil);
        inhalt.setWidthFull();
        inhalt.setAlignItems(Alignment.CENTER);
        inhalt.getStyle().set("flex-wrap", "wrap").set("min-width", "0");
        inhalt.setFlexGrow(1, information);
        karte.add(inhalt);

        // Buchdetails über die Buch-ID öffnen
        karte.addClickListener(event -> getUI().ifPresent(
                ui -> ui.navigate("tagebuch/buch/" + buch.getId())));
        return karte;
    }

    // Erstellt einen Balken für den prozentualen Lesefortschritt
    private Div erstelleFortschrittsbalken(int prozent) {
        Div balken = new Div();
        balken.getStyle()
                .set("height", "7px")
                .set("width", "100%")
                .set("background", "var(--readly-rahmen)")
                .set("border-radius", "8px")
                .set("overflow", "hidden")
                .set("margin-top", "8px");

        Div fuellung = new Div();
        fuellung.getStyle()
                .set("height", "100%")
                .set("width", prozent + "%")
                .set("background", "var(--readly-primaer)");
        balken.add(fuellung);
        return balken;
    }

    // Erstellt eine Karte für eine Kennzahl
    private Div erstelleStatistikKarte(String bezeichnung, Span wert, String einheit) {
        Div karte = erstelleKarte();
        karte.getStyle().set("flex", "1");

        Span label = new Span(bezeichnung);
        label.getStyle()
                .set("display", "block")
                .set("color", "var(--readly-text-sekundaer)");
        wert.getStyle()
                .set("font-size", "30px")
                .set("font-weight", "600")
                .set("color", "var(--readly-text)");

        karte.add(label, wert, new Span(" " + einheit));
        return karte;
    }

    private Div erstelleKarte() {
        Div karte = new Div();
        karte.setWidthFull();
        karte.getStyle()
                .set("background", "var(--readly-flaeche)")
                .set("border", "1px solid var(--readly-rahmen)")
                .set("border-radius", "16px")
                .set("padding", "20px")
                .set("box-sizing", "border-box")
                .set("min-width", "0")
                .set("overflow-wrap", "anywhere");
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
