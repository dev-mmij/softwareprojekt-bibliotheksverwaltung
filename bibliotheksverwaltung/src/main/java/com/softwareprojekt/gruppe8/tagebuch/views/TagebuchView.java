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
import com.vaadin.flow.component.dependency.StyleSheet;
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
import org.vaadin.lineawesome.LineAwesomeIconUrl;


@Route(value = "tagebuch", layout = MainLayout.class)
@Menu(title = "Mein Lesetagebuch", order = 210, icon = LineAwesomeIconUrl.BOOK_OPEN_SOLID)
@PermitAll
@StyleSheet("context://styles/tagebuch/tagebuch-common.css")
@StyleSheet("context://styles/tagebuch/tagebuch.css")
@StyleSheet("context://styles/tagebuch/lesestatistik.css")
@StyleSheet("context://styles/tagebuch/lesekalender.css")
@StyleSheet("context://styles/tagebuch/buecherarchiv.css")
@StyleSheet("context://styles/tagebuch/abzeichen.css")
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

        VerticalLayout seitenContainer = ReadlyUi.erstelleSeitenContainer(this, "tagebuch");

        H1 titel = new H1("Mein Lesetagebuch");
        titel.addClassName("tagebuch-titel");

        Paragraph beschreibung = new Paragraph(
                "Verfolge deinen Lesefortschritt für jedes Buch.");
        beschreibung.addClassName("tagebuch-beschreibung");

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
        kopf.addClassName("tagebuch-kopf");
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
        bereichTitel.addClassName("tagebuch-bereichstitel");

        buchListe.setWidthFull();
        buchListe.setPadding(false);
        buchListe.setSpacing(true);

        Div tagesKarte = erstelleStatistikKarte("Heute insgesamt", heuteGesamt, "Seiten");
        Div buecherKarte = erstelleStatistikKarte("Aktive Bücher", aktiveBuecher, "Bücher");
        HorizontalLayout statistik = new HorizontalLayout(tagesKarte, buecherKarte);
        statistik.setWidthFull();
        ReadlyUi.konfiguriereKennzahlen(statistik, "tagebuch");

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
        Div karte = ReadlyUi.erstelleKarte("tagebuch-karte", true);
        karte.addClassName("tagebuch-buchkarte");

        String coverUrl = buch.getCoverUrl();
        Image cover = new Image(
                coverUrl == null || coverUrl.isBlank()
                        ? "/images/cover-placeholder.png" : coverUrl,
                "Buchcover: " + (buch.getTitel() == null ? "Ohne Titel" : buch.getTitel()));
        cover.addClassName("tagebuch-cover");
        cover.getElement().setAttribute("onerror",
                "this.onerror=null;this.src='/images/cover-placeholder.png';");

        VerticalLayout information = new VerticalLayout();
        information.setPadding(false);
        information.setSpacing(false);
        information.setWidthFull();
        information.addClassName("tagebuch-buchinfo");

        H2 buchTitel = new H2(buch.getTitel() == null ? "Ohne Titel" : buch.getTitel());
        buchTitel.addClassName("tagebuch-buchtitel");

        Span status = new Span(Lesestatus.LESE_ICH_GERADE.getAnzeigename());
        status.addClassName("tagebuch-lesestatus");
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
        pfeil.addClassName("tagebuch-buchdetails");

        HorizontalLayout inhalt = new HorizontalLayout(cover, information, pfeil);
        inhalt.setWidthFull();
        inhalt.setAlignItems(Alignment.CENTER);
        inhalt.addClassName("tagebuch-buchzeile");
        karte.add(inhalt);

        // Buchdetails über die Buch-ID öffnen
        karte.addClickListener(event -> getUI().ifPresent(
                ui -> ui.navigate("tagebuch/buch/" + buch.getId())));
        return karte;
    }

    // Erstellt einen Balken für den prozentualen Lesefortschritt
    private Div erstelleFortschrittsbalken(int prozent) {
        Div balken = new Div();
        balken.addClassName("tagebuch-fortschrittsbalken");

        Div fuellung = new Div();
        fuellung.addClassName("tagebuch-fortschrittsfuellung");
        fuellung.getElement().getStyle().set("--tagebuch-fortschritt", prozent + "%");
        balken.add(fuellung);
        return balken;
    }

    // Erstellt eine Karte für eine Kennzahl
    private Div erstelleStatistikKarte(String bezeichnung, Span wert, String einheit) {
        Div karte = ReadlyUi.erstelleKarte("tagebuch-karte", true);
        karte.addClassName("tagebuch-kennzahl");

        Span label = new Span(bezeichnung);
        label.addClassName("tagebuch-kennzahl-label");
        wert.addClassName("tagebuch-kennzahl-wert");

        karte.add(label, wert, new Span(" " + einheit));
        return karte;
    }
}
