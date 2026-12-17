//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.views;

import com.softwareprojekt.gruppe8.common.views.ReadlySeitennavigation;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.tagebuch.service.BelohnungService;
import com.softwareprojekt.gruppe8.tagebuch.service.BelohnungService.BelohnungsAnzeige;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import static com.softwareprojekt.gruppe8.tagebuch.views.ReadlyUi.erstelleWerkzeugleiste;
import static com.softwareprojekt.gruppe8.tagebuch.views.ReadlyUi.zeigeFehler;

// Interne Ansicht der persönlichen Erfolge; Navigation und Benutzerprüfung erfolgen in ChallengeView.
@StyleSheet("context://styles/tagebuch/tagebuch-common.css")
@StyleSheet("context://styles/tagebuch/abzeichen.css")
@StyleSheet("context://styles/tagebuch/challenge.css")
@StyleSheet("context://styles/tagebuch/meineerfolge.css")
public class MeineErfolgeView extends VerticalLayout {

    private static final DateTimeFormatter DATUM_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final int ERFOLGE_PRO_SEITE = 6;
    private static final String STANDARD_DARSTELLUNG = "Karten";

    private final BelohnungService belohnungService;
    private final Consumer<Boolean> neuLaden;
    private int erfolgeZeitraum = 0;
    private YearMonth erfolgeMonat = YearMonth.now();
    private int erfolgeSeite;
    private String erfolgeKategorie = "Alle Erfolge";
    private String erfolgeDarstellung = STANDARD_DARSTELLUNG;
    private String fokusBelohnung;
    private boolean fokusAusNavigation;

    // Initialisiert die eingebettete Ansicht ohne eigene Route oder zusätzliche Datenbankabfrage.
    MeineErfolgeView(BelohnungService belohnungService, Consumer<Boolean> neuLaden) {
        this.belohnungService = belohnungService;
        this.neuLaden = neuLaden;
        setWidthFull();
        setPadding(false);
        setSpacing(true);
        addClassName("erfolge-view");
    }

    // Setzt die Seitennavigation und eine bisherige Auswahl beim Tab- oder Routenwechsel zurück.
    void setzeNavigationZurueck() {
        fokusBelohnung = null;
        fokusAusNavigation = false;
        erfolgeSeite = 0;
    }

    // Übernimmt eine direkte Navigation zu einer Belohnung aus dem Kalender oder einer Challenge.
    void fokussiereBelohnung(String schluessel) {
        fokusBelohnung = schluessel;
        fokusAusNavigation = true;
        erfolgeKategorie = "Alle Erfolge";
    }

    // Setzt die Ansicht beim Benutzerwechsel zurück und erhält nur ein aktuelles Navigationsziel.
    void setzeBenutzerZurueck() {
        erfolgeSeite = 0;
        erfolgeKategorie = "Alle Erfolge";
        erfolgeDarstellung = STANDARD_DARSTELLUNG;
        erfolgeZeitraum = 0;
        erfolgeMonat = YearMonth.now();
        if (!fokusAusNavigation) fokusBelohnung = null;
    }

    // Lädt die Belohnungen und zeigt die ausgewählte Darstellung ohne weiteren Kalender.
    void ladeErfolge(User benutzer, boolean pruefen) {
        removeAll();
        try {
            if (pruefen) belohnungService.pruefeLeseserie(benutzer.getId());
            boolean direkt = fokusAusNavigation;
            fokusAusNavigation = false;
            List<BelohnungsAnzeige> belohnungen;
            if (direkt || erfolgeZeitraum == 0) {
                belohnungen = belohnungService.findeAlleAnzeigen(benutzer.getId());
            } else {
                LocalDate start = erfolgeZeitraum == 1 ? erfolgeMonat.atDay(1).withDayOfYear(1) : erfolgeMonat.atDay(1);
                LocalDate ende = erfolgeZeitraum == 1 ? LocalDate.of(erfolgeMonat.getYear(), 12, 31) : erfolgeMonat.atEndOfMonth();
                belohnungen = belohnungService.findeAnzeigenImZeitraum(benutzer.getId(), start, ende);
            }
            if (direkt) {
                var ziel = belohnungen.stream().filter(b -> b.schluessel().equals(fokusBelohnung)).findFirst();
                if (ziel.isPresent()) {
                    erfolgeMonat = YearMonth.from(ziel.get().datum());
                    erfolgeZeitraum = 2;
                } else {
                    fokusBelohnung = null;
                    zeigeFehler("Diese Belohnung ist nicht verfügbar.");
                }
            }
            Tab gesamt = new Tab("Gesamt");
            Tab jahr = new Tab("Jahr");
            Tab monat = new Tab("Monat");
            Tabs zeitraum = new Tabs(gesamt, jahr, monat);
            zeitraum.setSelectedIndex(erfolgeZeitraum);
            zeitraum.addSelectedChangeListener(event -> {
                erfolgeZeitraum = zeitraum.getSelectedIndex();
                erfolgeSeite = 0;
                fokusBelohnung = null;
                neuLaden.accept(false);
            });
            add(erstelleWerkzeugleiste(zeitraum, () -> neuLaden.accept(true)));
            if (erfolgeZeitraum != 0) add(erstelleZeitraumnavigation());
            List<BelohnungsAnzeige> auswahl = belohnungService.filtereAnzeigen(belohnungen,
                    erfolgeZeitraum == 0 ? null : erfolgeMonat.getYear(),
                    erfolgeZeitraum == 2 ? erfolgeMonat : null, null);
            zeigeBelohnungsUebersicht(auswahl);
            zeigeErfolgsverlauf(auswahl, direkt);
        } catch (RuntimeException exception) {
            fokusAusNavigation = false;
            zeigeFehler("Erfolge konnten nicht geladen werden: " + exception.getMessage());
        }
    }

    // Wechselt den Zeitraum des Erfolgsverlaufs.
    private HorizontalLayout erstelleZeitraumnavigation() {
        Button zurueck = new Button("‹", event -> verschiebeZeitraum(-1));
        Button weiter = new Button("›", event -> verschiebeZeitraum(1));
        zurueck.getElement().setAttribute("aria-label", "Vorheriger Zeitraum");
        weiter.getElement().setAttribute("aria-label", "Nächster Zeitraum");
        weiter.setEnabled(erfolgeZeitraum == 1 ? erfolgeMonat.getYear() < LocalDate.now().getYear()
                : erfolgeMonat.isBefore(YearMonth.now()));
        zurueck.setEnabled(erfolgeZeitraum == 1 ? erfolgeMonat.getYear() > 1 : erfolgeMonat.isAfter(YearMonth.of(1, 1)));
        Span titel = new Span(erfolgeZeitraum == 1 ? String.valueOf(erfolgeMonat.getYear())
                : erfolgeMonat.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.GERMAN)));
        titel.addClassName("erfolge-zeitraumtitel");
        HorizontalLayout navigation = new HorizontalLayout(zurueck, titel, weiter);
        navigation.setAlignItems(Alignment.CENTER);
        return navigation;
    }

    // Verschiebt den ausgewählten Zeitraum und setzt die Seitennavigation zurück.
    private void verschiebeZeitraum(int richtung) {
        erfolgeMonat = erfolgeZeitraum == 1 ? erfolgeMonat.plusYears(richtung) : erfolgeMonat.plusMonths(richtung);
        if (erfolgeMonat.isAfter(YearMonth.now())) erfolgeMonat = YearMonth.now();
        erfolgeSeite = 0;
        fokusBelohnung = null;
        neuLaden.accept(false);
    }

    // Zeigt die Kennzahlen des Zeitraums unabhängig vom Kategorienfilter.
    private void zeigeBelohnungsUebersicht(List<BelohnungsAnzeige> belohnungen) {
        Div raster = new Div();
        raster.setWidthFull();
        raster.addClassName("erfolge-raster");
        raster.add(erstelleErfolgskennzahl("Gesammelte Punkte", belohnungService.summiereAnzeigen(belohnungen), VaadinIcon.COIN_PILES),
                erstelleErfolgskennzahl("Erhaltene Abzeichen", belohnungService.zaehleAnzeigen(belohnungen), VaadinIcon.MEDAL),
                erstelleErfolgskennzahl("Erfolgreiche Challenges", belohnungen.stream().filter(b -> !b.leseserie()).count(), VaadinIcon.TROPHY));
        add(raster);
    }

    // Erstellt eine Kennzahlenkarte mit passendem Vaadin-Symbol im Readly-Design.
    private Div erstelleErfolgskennzahl(String label, long wert, VaadinIcon iconTyp) {
        Div karte = ReadlyUi.erstelleKarte("challenge-karte", true);
        Icon icon = iconTyp.create();
        icon.addClassName("erfolge-kennzahl-icon");
        icon.getElement().setAttribute("aria-hidden", "true");
        Div symbol = new Div(icon);
        symbol.addClassName("erfolge-kennzahl-symbol");
        Span zahl = new Span(java.text.NumberFormat.getIntegerInstance(Locale.GERMAN).format(wert));
        zahl.addClassName("erfolge-kennzahl-wert");
        Span beschriftung = new Span(label);
        beschriftung.addClassName("erfolge-kennzahl-label");
        karte.addClassName("erfolge-kennzahl-karte");
        Div info = new Div(zahl, beschriftung);
        info.addClassName("erfolge-kennzahl-info");
        karte.add(symbol, info);
        return karte;
    }

    // Zeigt sechs chronologisch sortierte Erfolge pro Seite als Verlauf, Karten oder Diagramm mit Karten.
    private void zeigeErfolgsverlauf(List<BelohnungsAnzeige> belohnungen, boolean direkt) {
        Div karte = ReadlyUi.erstelleKarte("challenge-karte", true);
        H3 titel = new H3("Meine Erfolge");
        titel.addClassName("erfolge-verlaufstitel");
        Paragraph untertitel = new Paragraph("Deine Belohnungen und Meilensteine");
        untertitel.addClassName("erfolge-untertitel");
        Div titelblock = new Div(titel, untertitel);
        titelblock.addClassName("erfolge-titelblock");
        Div kopf = new Div(titelblock, erstelleDarstellungsSchalter());
        kopf.addClassName("erfolge-kopf");
        karte.add(kopf);
        Select<String> filter = new Select<>();
        filter.setItems("Alle Erfolge", "Challenges", "Leseserie");
        filter.setValue(erfolgeKategorie);
        filter.getElement().setAttribute("aria-label", "Erfolge filtern");
        filter.addValueChangeListener(event -> {
            erfolgeKategorie = event.getValue();
            erfolgeSeite = 0;
            fokusBelohnung = null;
            neuLaden.accept(false);
        });
        List<BelohnungsAnzeige> auswahl = belohnungen.stream().filter(b -> "Alle Erfolge".equals(erfolgeKategorie)
                || ("Leseserie".equals(erfolgeKategorie) == b.leseserie())).toList();
        int seiten = Math.max(1, (auswahl.size() + ERFOLGE_PRO_SEITE - 1) / ERFOLGE_PRO_SEITE);
        if (direkt && fokusBelohnung != null) {
            for (int i = 0; i < auswahl.size(); i++) {
                if (auswahl.get(i).schluessel().equals(fokusBelohnung)) {
                    erfolgeSeite = i / ERFOLGE_PRO_SEITE;
                    break;
                }
            }
        }
        erfolgeSeite = Math.min(erfolgeSeite, seiten - 1);
        boolean karten = !"Verlauf".equals(erfolgeDarstellung);
        if ("Diagramm".equals(erfolgeDarstellung)) {
            karte.add(erstellePunktediagramm(auswahl));
        }
        String ueberschrift = karten ? "Erhaltene Belohnungen" : "Erfolgsverlauf";
        H3 listenTitel = new H3(ueberschrift + " (" + auswahl.size() + ")");
        listenTitel.addClassName("erfolge-listen-titel");
        Div auswahlLeiste = new Div(listenTitel, filter);
        auswahlLeiste.addClassName("erfolge-auswahl-leiste");
        filter.addClassName("erfolge-filter");
        karte.add(auswahlLeiste);
        if (auswahl.isEmpty()) karte.add(new Paragraph("Keine Belohnungen in diesem Zeitraum."));
        else {
            Div liste = new Div();
            liste.setWidthFull();
            if (karten) liste.addClassName("erfolge-kartenraster");
            karte.add(liste);
            for (BelohnungsAnzeige b : auswahl.subList(erfolgeSeite * ERFOLGE_PRO_SEITE,
                    Math.min(auswahl.size(), (erfolgeSeite + 1) * ERFOLGE_PRO_SEITE))) {
                Div eintrag = karten ? erstelleErfolgskarte(b) : erstelleVerlaufseintrag(b);
                liste.add(eintrag);
                if (b.schluessel().equals(fokusBelohnung)) {
                    eintrag.addClassName("erfolge-fokussiert");
                    if (direkt) eintrag.getElement().executeJs("this.scrollIntoView({block:'center', behavior:'smooth'})");
                }
            }
            karte.add(ReadlySeitennavigation.erstelle(erfolgeSeite, seiten, zielseite -> {
                erfolgeSeite = zielseite;
                fokusBelohnung = null;
                neuLaden.accept(false);
            }));
        }
        add(karte);
    }

    // Zeigt Karten, Verlauf und Diagramm als beschriftete Icon-Schalter rechts im Kopfbereich.
    private Div erstelleDarstellungsSchalter() {
        Div schalter = new Div(
                erstelleDarstellungsButton(STANDARD_DARSTELLUNG, VaadinIcon.GRID_SMALL),
                erstelleDarstellungsButton("Verlauf", VaadinIcon.LINES_LIST),
                erstelleDarstellungsButton("Diagramm", VaadinIcon.PIE_CHART));
        schalter.getElement().setAttribute("role", "group");
        schalter.getElement().setAttribute("aria-label", "Darstellung der Erfolge");
        schalter.addClassName("erfolge-darstellungsschalter");
        return schalter;
    }

    // Wechselt die Darstellung, ohne den Zeitraum, die Seite oder den fokussierten Erfolg zu ändern.
    private Button erstelleDarstellungsButton(String wert, VaadinIcon iconTyp) {
        Icon icon = iconTyp.create();
        icon.setSize("15px");
        Button button = new Button(wert, icon, event -> {
            if (!wert.equals(erfolgeDarstellung)) {
                erfolgeDarstellung = wert;
                neuLaden.accept(false);
            }
        });
        boolean aktiv = wert.equals(erfolgeDarstellung);
        button.getElement().setAttribute("aria-pressed", Boolean.toString(aktiv));
        button.getElement().setAttribute("aria-label", wert + " anzeigen");
        button.addClassName("erfolge-darstellungsbutton");
        return button;
    }

    // Erstellt einen einzelnen Eintrag mit Datum, Symbol, Kategorie und Punkten.
    private Div erstelleVerlaufseintrag(BelohnungsAnzeige b) {
        Span datum = new Span(b.datum().format(DATUM_FORMAT));
        datum.addClassName("erfolge-verlauf-datum");
        Span symbol = AbzeichenDarstellung.symbol(belohnungService.belohnungsSymbol(b));
        symbol.addClassName("erfolge-verlauf-symbol");
        Span name = new Span(b.anzeigename());
        name.addClassName("erfolge-verlauf-name");
        Span typ = new Span(b.leseserie() ? "Leseserie · " + b.tage() + " Tage" : (b.challengeTitel() == null || b.challengeTitel().isBlank() ? "Challenge" : b.challengeTitel()) + " · Challenge");
        typ.addClassName("erfolge-verlauf-typ");
        Div info = new Div(name, typ);
        info.addClassName("erfolge-verlauf-info");
        Span punkte = new Span("+" + java.text.NumberFormat.getIntegerInstance(Locale.GERMAN).format(b.punkte()) + " Punkte");
        punkte.addClassName("erfolge-verlauf-punkte");
        Div zeile = new Div(datum, symbol, info, punkte);
        zeile.addClassName("erfolge-verlaufszeile");
        return zeile;
    }

    // Zeigt eine erhaltene Belohnung als kompakte Karte mit Datum und Punkten.
    private Div erstelleErfolgskarte(BelohnungsAnzeige b) {
        Span symbol = AbzeichenDarstellung.symbol(belohnungService.belohnungsSymbol(b));
        symbol.addClassName("erfolge-karte-symbol");
        H3 name = new H3(b.anzeigename());
        name.addClassName("erfolge-karte-name");
        String titel = b.leseserie()
                ? b.tage() + (b.tage() == 1 ? " Tag Leseserie" : " Tage Leseserie")
                : b.challengeTitel();
        String kategorie = b.leseserie() ? "Leseserie" : "Challenges";
        Span datum = new Span(kategorie + " · " + b.datum().format(DATUM_FORMAT));
        datum.addClassName("erfolge-karte-datum");
        Span punkte = new Span("+" + java.text.NumberFormat.getIntegerInstance(Locale.GERMAN).format(b.punkte()) + " Punkte");
        punkte.addClassName("erfolge-karte-punkte");
        Span freigeschaltet = new Span("✓ Freigeschaltet");
        freigeschaltet.addClassName("erfolge-freigeschaltet");
        Div karte = new Div(freigeschaltet, symbol, name);
        if (titel != null && !titel.isBlank()) {
            Span aufgabe = new Span(titel);
            aufgabe.addClassName("erfolge-karte-aufgabe");
            karte.add(aufgabe);
        }
        karte.add(datum, punkte);
        karte.addClassName("erfolge-erfolgskarte");
        return karte;
    }

    // Zeigt den Ring links und die Punkteverteilung mit Balken rechts; bei wenig Platz untereinander.
    private Div erstellePunktediagramm(List<BelohnungsAnzeige> belohnungen) {
        long challengePunkte = belohnungen.stream().filter(b -> !b.leseserie()).mapToLong(BelohnungsAnzeige::punkte).sum();
        long serienPunkte = belohnungen.stream().filter(BelohnungsAnzeige::leseserie).mapToLong(BelohnungsAnzeige::punkte).sum();
        long challengeAnzahl = belohnungen.stream().filter(b -> !b.leseserie()).count();
        long serienAnzahl = belohnungen.stream().filter(BelohnungsAnzeige::leseserie).count();
        long gesamt = challengePunkte + serienPunkte;
        double anteil = gesamt > 0 ? 100.0 * challengePunkte / gesamt : 0;
        Div ring = new Div();
        ring.addClassName("erfolge-ring");
        if (gesamt > 0) ring.addClassName("erfolge-ring-mit-punkten");
        ring.getElement().getStyle().set("--erfolge-anteil", anteil + "%");
        var zahlen = java.text.NumberFormat.getIntegerInstance(Locale.GERMAN);
        Span zahl = new Span(zahlen.format(gesamt));
        zahl.addClassName("erfolge-ring-wert");
        Span beschriftung = new Span("Gesammelte Punkte");
        beschriftung.addClassName("erfolge-ring-label");
        Div mitte = new Div(zahl, beschriftung);
        mitte.addClassName("erfolge-mitte");
        ring.add(mitte);
        ring.getElement().setAttribute("role", "img");
        ring.getElement().setAttribute("aria-label", "Punkteverteilung: Challenges " + challengePunkte + ", Leseserie " + serienPunkte);
        Div ringBereich = new Div(ring);
        ringBereich.addClassName("erfolge-ring-bereich");
        H3 titel = new H3("Punkte nach Kategorie");
        titel.addClassName("erfolge-diagrammtitel");
        Div legende = new Div(titel,
                erstelleDiagrammLegende("Challenges", challengePunkte, challengeAnzahl, gesamt, "erfolge-legende-challenges"),
                erstelleDiagrammLegende("Leseserie", serienPunkte, serienAnzahl, gesamt, "erfolge-legende-leseserie"));
        legende.addClassName("erfolge-legende");
        Div diagramm = new Div(ringBereich, legende);
        diagramm.addClassName("erfolge-diagramm");
        return diagramm;
    }

    // Erstellt eine Kategorie mit Punktzahl, Anteil, Anzahl der Abzeichen und einem Fortschrittsbalken.
    private Div erstelleDiagrammLegende(String name, long punkte, long anzahl, long gesamt, String farbklasse) {
        double anteil = gesamt > 0 ? 100.0 * punkte / gesamt : 0;
        double balkenbreite = Math.max(0, Math.min(100, anteil));
        Span markierung = new Span();
        markierung.addClassName("erfolge-legende-markierung");
        Span label = new Span(name);
        label.addClassName("erfolge-legende-label");
        Span wert = new Span(java.text.NumberFormat.getIntegerInstance(Locale.GERMAN).format(punkte) + " Punkte");
        wert.addClassName("erfolge-legende-wert");
        Div zeile = new Div(markierung, label, wert);
        zeile.addClassName("erfolge-legendenzeile");
        Div fuellung = new Div();
        fuellung.addClassName("erfolge-legende-fuellung");
        fuellung.getElement().getStyle().set("--tagebuch-fortschritt", balkenbreite + "%");
        Div balken = new Div(fuellung);
        balken.addClassName("erfolge-legende-balken");
        balken.getElement().setAttribute("aria-hidden", "true");
        var prozentFormat = java.text.NumberFormat.getNumberInstance(Locale.GERMAN);
        prozentFormat.setMaximumFractionDigits(1);
        Span details = new Span(prozentFormat.format(anteil) + "% der Punkte · " + anzahl + " Abzeichen");
        details.addClassName("erfolge-legende-details");
        Div kategorie = new Div(zeile, balken, details);
        kategorie.addClassName("erfolge-kategorie");
        kategorie.addClassName(farbklasse);
        return kategorie;
    }

}
