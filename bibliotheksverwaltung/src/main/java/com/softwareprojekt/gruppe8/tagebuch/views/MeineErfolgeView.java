//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.views;

import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.tagebuch.service.BelohnungService;
import com.softwareprojekt.gruppe8.tagebuch.service.BelohnungService.BelohnungsAnzeige;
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

import static com.softwareprojekt.gruppe8.tagebuch.views.ChallengeView.erstelleKarte;
import static com.softwareprojekt.gruppe8.tagebuch.views.ChallengeView.erstelleWerkzeugleiste;
import static com.softwareprojekt.gruppe8.tagebuch.views.ChallengeView.zeigeFehler;

// Interne Ansicht der persönlichen Erfolge; Navigation und Benutzerprüfung erfolgen in ChallengeView.
public class MeineErfolgeView extends VerticalLayout {

    private static final DateTimeFormatter DATUM_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final int ERFOLGE_PRO_SEITE = 6;

    private final BelohnungService belohnungService;
    private final Consumer<Boolean> neuLaden;
    private int erfolgeZeitraum = 0;
    private YearMonth erfolgeMonat = YearMonth.now();
    private int erfolgeSeite;
    private String erfolgeKategorie = "Alle Erfolge";
    private String erfolgeDarstellung = "Verlauf";
    private String fokusBelohnung;
    private boolean fokusAusNavigation;

    // Initialisiert die eingebettete Ansicht ohne eigene Route oder zusätzliche Datenbankabfrage.
    MeineErfolgeView(BelohnungService belohnungService, Consumer<Boolean> neuLaden) {
        this.belohnungService = belohnungService;
        this.neuLaden = neuLaden;
        setWidthFull();
        setPadding(false);
        setSpacing(true);
        getStyle().set("min-width", "0").set("box-sizing", "border-box");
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
        erfolgeDarstellung = "Verlauf";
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
        titel.getStyle().set("font-weight", "600");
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
        raster.getStyle().set("display", "grid").set("grid-template-columns", "repeat(auto-fit, minmax(min(180px, 100%), 1fr))").set("gap", "12px");
        raster.add(erstelleErfolgskennzahl("Gesammelte Punkte", belohnungService.summiereAnzeigen(belohnungen), VaadinIcon.COIN_PILES),
                erstelleErfolgskennzahl("Erhaltene Abzeichen", belohnungService.zaehleAnzeigen(belohnungen), VaadinIcon.MEDAL),
                erstelleErfolgskennzahl("Erfolgreiche Challenges", belohnungen.stream().filter(b -> !b.leseserie()).count(), VaadinIcon.TROPHY));
        add(raster);
    }

    // Erstellt eine Kennzahlenkarte mit passendem Vaadin-Symbol im Readly-Design.
    private Div erstelleErfolgskennzahl(String label, long wert, VaadinIcon iconTyp) {
        Div karte = erstelleKarte();
        Icon icon = iconTyp.create();
        icon.setSize("24px");
        icon.getStyle().set("color", "var(--readly-primaer)");
        icon.getElement().setAttribute("aria-hidden", "true");
        Div symbol = new Div(icon);
        symbol.getStyle().set("width", "44px").set("height", "44px")
                .set("border-radius", "50%").set("display", "grid").set("place-items", "center")
                .set("flex-shrink", "0")
                .set("background", "color-mix(in srgb, var(--readly-primaer) 10%, var(--readly-flaeche))");
        Span zahl = new Span(java.text.NumberFormat.getIntegerInstance(Locale.GERMAN).format(wert));
        zahl.getStyle().set("display", "block").set("font-size", "1.8rem").set("font-weight", "600").set("color", "var(--readly-primaer)");
        Span beschriftung = new Span(label);
        beschriftung.getStyle().set("color", "var(--readly-text-sekundaer)").set("font-size", "0.9rem");
        Div info = new Div(zahl, beschriftung);
        info.getStyle().set("min-width", "0");
        karte.getStyle().set("display", "flex").set("align-items", "center")
                .set("justify-content", "center").set("gap", "12px")
                .set("text-align", "left").set("padding", "20px 12px");
        karte.add(symbol, info);
        return karte;
    }

    // Zeigt sechs chronologisch sortierte Erfolge pro Seite als Verlauf, Karten oder Diagramm mit Karten.
    private void zeigeErfolgsverlauf(List<BelohnungsAnzeige> belohnungen, boolean direkt) {
        Div karte = erstelleKarte();
        H3 titel = new H3("Meine Erfolge");
        titel.getStyle().set("font-family", "var(--readly-schrift-ueberschrift)")
                .set("font-size", "1.65rem").set("margin", "0");
        Paragraph untertitel = new Paragraph("Deine Belohnungen und Meilensteine");
        untertitel.getStyle().set("color", "var(--readly-text-sekundaer)").set("margin", "4px 0 0");
        Div titelblock = new Div(titel, untertitel);
        titelblock.getStyle().set("flex", "1 1 240px").set("min-width", "0");
        Div kopf = new Div(titelblock, erstelleDarstellungsSchalter());
        kopf.getStyle().set("display", "flex").set("align-items", "flex-start")
                .set("justify-content", "space-between").set("flex-wrap", "wrap").set("gap", "12px")
                .set("margin-bottom", "16px");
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
        listenTitel.getStyle().set("margin", "0").set("font-size", "1.1rem");
        Div auswahlLeiste = new Div(listenTitel, filter);
        auswahlLeiste.getStyle().set("display", "flex").set("align-items", "center")
                .set("justify-content", "space-between").set("flex-wrap", "wrap").set("gap", "12px")
                .set("margin", "12px 0");
        filter.getStyle().set("margin-inline-start", "auto").set("max-width", "100%");
        karte.add(auswahlLeiste);
        if (auswahl.isEmpty()) karte.add(new Paragraph("Keine Belohnungen in diesem Zeitraum."));
        else {
            Div liste = new Div();
            liste.setWidthFull();
            if (karten) liste.getStyle().set("display", "grid")
                    .set("grid-template-columns", "repeat(auto-fit, minmax(min(100%, max(220px, calc((100% - 24px) / 3))), 1fr))")
                    .set("gap", "12px");
            karte.add(liste);
            for (BelohnungsAnzeige b : auswahl.subList(erfolgeSeite * ERFOLGE_PRO_SEITE,
                    Math.min(auswahl.size(), (erfolgeSeite + 1) * ERFOLGE_PRO_SEITE))) {
                Div eintrag = karten ? erstelleErfolgskarte(b) : erstelleVerlaufseintrag(b);
                liste.add(eintrag);
                if (b.schluessel().equals(fokusBelohnung)) {
                    eintrag.getStyle().set("border", "2px solid var(--readly-primaer)")
                            .set("background", "color-mix(in srgb, var(--readly-primaer) 8%, var(--readly-flaeche))");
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
                erstelleDarstellungsButton("Karten", VaadinIcon.GRID_SMALL),
                erstelleDarstellungsButton("Verlauf", VaadinIcon.LINES_LIST),
                erstelleDarstellungsButton("Diagramm", VaadinIcon.PIE_CHART));
        schalter.getElement().setAttribute("role", "group");
        schalter.getElement().setAttribute("aria-label", "Darstellung der Erfolge");
        schalter.getStyle().set("display", "flex").set("flex-wrap", "wrap")
                .set("justify-content", "flex-end").set("align-items", "center")
                .set("margin-inline-start", "auto").set("gap", "6px").set("max-width", "100%");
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
        button.getStyle().set("margin", "0").set("padding", "0 12px")
                .set("height", "36px").set("min-width", "0").set("border-radius", "8px")
                .set("font-size", "0.85rem").set("white-space", "nowrap")
                .set("background", aktiv ? "var(--readly-primaer)"
                        : "color-mix(in srgb, var(--readly-primaer) 7%, var(--readly-flaeche))")
                .set("color", aktiv ? "white" : "var(--readly-text)");
        return button;
    }

    // Erstellt einen einzelnen Eintrag mit Datum, Symbol, Kategorie und Punkten.
    private Div erstelleVerlaufseintrag(BelohnungsAnzeige b) {
        Span datum = new Span(b.datum().format(DATUM_FORMAT));
        datum.getStyle().set("color", "var(--readly-text-sekundaer)").set("font-size", "0.9rem");
        Span symbol = new Span(belohnungService.belohnungsSymbol(b));
        symbol.getStyle().set("font-size", "1.8rem").set("min-width", "42px");
        Span name = new Span(b.anzeigename());
        name.getStyle().set("font-weight", "600").set("display", "block");
        Span typ = new Span(b.leseserie() ? "Leseserie · " + b.tage() + " Tage" : (b.challengeTitel() == null || b.challengeTitel().isBlank() ? "Challenge" : b.challengeTitel()) + " · Challenge");
        typ.getStyle().set("font-size", "0.85rem").set("color", "var(--readly-text-sekundaer)");
        Div info = new Div(name, typ);
        info.getStyle().set("flex", "1 1 160px").set("min-width", "0");
        Span punkte = new Span("+" + java.text.NumberFormat.getIntegerInstance(Locale.GERMAN).format(b.punkte()) + " Punkte");
        punkte.getStyle().set("font-weight", "600").set("color", "var(--readly-primaer)").set("white-space", "nowrap");
        Div zeile = new Div(datum, symbol, info, punkte);
        zeile.getStyle().set("display", "flex").set("align-items", "center").set("flex-wrap", "wrap")
                .set("gap", "16px").set("padding", "14px").set("margin-bottom", "8px")
                .set("border", "1px solid var(--readly-rahmen)").set("border-radius", "10px");
        return zeile;
    }

    // Zeigt eine erhaltene Belohnung als kompakte Karte mit Datum und Punkten.
    private Div erstelleErfolgskarte(BelohnungsAnzeige b) {
        Span symbol = new Span(belohnungService.belohnungsSymbol(b));
        symbol.getStyle().set("font-size", "2.5rem").set("line-height", "1.2");
        H3 name = new H3(b.anzeigename());
        name.getStyle().set("margin", "0").set("font-size", "1.15rem")
                .set("font-family", "var(--readly-schrift-ueberschrift)");
        String kategorie = b.leseserie() ? "Leseserie · " + b.tage() + " Tage"
                : (b.challengeTitel() == null || b.challengeTitel().isBlank() ? "Challenge" : b.challengeTitel() + " · Challenge");
        Span typ = new Span(kategorie);
        Span datum = new Span(b.datum().format(DATUM_FORMAT));
        typ.getStyle().set("font-size", "0.85rem").set("color", "var(--readly-text-sekundaer)");
        datum.getStyle().set("font-size", "0.85rem").set("color", "var(--readly-text-sekundaer)");
        Span punkte = new Span("+" + java.text.NumberFormat.getIntegerInstance(Locale.GERMAN).format(b.punkte()) + " Punkte");
        punkte.getStyle().set("color", "var(--readly-primaer)").set("font-weight", "600");
        Span freigeschaltet = new Span("✓ Freigeschaltet");
        freigeschaltet.getStyle().set("font-size", "0.8rem").set("color", "var(--lumo-success-text-color, #28784d)");
        punkte.getStyle().set("font-size", "1.15rem");
        Div karte = new Div(freigeschaltet, symbol, name, typ, datum, punkte);
        karte.getStyle().set("display", "flex").set("flex-direction", "column")
                .set("align-items", "center").set("text-align", "center").set("gap", "8px")
                .set("padding", "22px 12px").set("min-width", "0").set("box-sizing", "border-box")
                .set("border", "1px solid var(--readly-rahmen)").set("border-radius", "12px");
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
        String challengeFarbe = "var(--readly-primaer)";
        String serienFarbe = "#b58a43";
        Div ring = new Div();
        ring.getStyle().set("width", "230px").set("aspect-ratio", "1 / 1").set("max-width", "100%")
                .set("border-radius", "50%").set("display", "grid").set("place-items", "center")
                .set("background", gesamt > 0 ? "conic-gradient(" + challengeFarbe + " 0% " + anteil
                        + "%, " + serienFarbe + " " + anteil + "% 100%)" : "var(--readly-rahmen)");
        var zahlen = java.text.NumberFormat.getIntegerInstance(Locale.GERMAN);
        Span zahl = new Span(zahlen.format(gesamt));
        zahl.getStyle().set("font-size", "2.1rem").set("font-weight", "600")
                .set("font-family", "var(--readly-schrift-ueberschrift)");
        Span beschriftung = new Span("Gesammelte Punkte");
        beschriftung.getStyle().set("font-size", "0.85rem").set("color", "var(--readly-text-sekundaer)");
        Div mitte = new Div(zahl, beschriftung);
        mitte.getStyle().set("width", "74%").set("height", "74%").set("border-radius", "50%")
                .set("background", "var(--readly-flaeche)").set("display", "flex")
                .set("flex-direction", "column").set("align-items", "center").set("justify-content", "center")
                .set("text-align", "center");
        ring.add(mitte);
        ring.getElement().setAttribute("role", "img");
        ring.getElement().setAttribute("aria-label", "Punkteverteilung: Challenges " + challengePunkte + ", Leseserie " + serienPunkte);
        Div ringBereich = new Div(ring);
        ringBereich.getStyle().set("flex", "1 1 270px").set("min-width", "0")
                .set("display", "flex").set("justify-content", "center").set("align-items", "center");
        H3 titel = new H3("Punkte nach Kategorie");
        titel.getStyle().set("font-size", "1rem").set("margin", "0");
        Div legende = new Div(titel,
                erstelleDiagrammLegende("Challenges", challengePunkte, challengeAnzahl, gesamt, challengeFarbe),
                erstelleDiagrammLegende("Leseserie", serienPunkte, serienAnzahl, gesamt, serienFarbe));
        legende.getStyle().set("display", "flex").set("flex-direction", "column").set("gap", "16px")
                .set("flex", "1.5 1 300px").set("min-width", "0");
        Div diagramm = new Div(ringBereich, legende);
        diagramm.getStyle().set("display", "flex").set("flex-wrap", "wrap").set("align-items", "center")
                .set("gap", "32px").set("padding", "18px 0 28px");
        return diagramm;
    }

    // Erstellt eine Kategorie mit Punktzahl, Anteil, Anzahl der Abzeichen und einem Fortschrittsbalken.
    private Div erstelleDiagrammLegende(String name, long punkte, long anzahl, long gesamt, String farbe) {
        double anteil = gesamt > 0 ? 100.0 * punkte / gesamt : 0;
        double balkenbreite = Math.max(0, Math.min(100, anteil));
        Span markierung = new Span();
        markierung.getStyle().set("width", "10px").set("height", "10px").set("border-radius", "50%")
                .set("background", farbe).set("flex-shrink", "0");
        Span label = new Span(name);
        label.getStyle().set("font-weight", "600");
        Span wert = new Span(java.text.NumberFormat.getIntegerInstance(Locale.GERMAN).format(punkte) + " Punkte");
        wert.getStyle().set("margin-inline-start", "auto").set("font-weight", "600");
        Div zeile = new Div(markierung, label, wert);
        zeile.getStyle().set("display", "flex").set("align-items", "center").set("flex-wrap", "wrap").set("gap", "8px");
        Div fuellung = new Div();
        fuellung.getStyle().set("width", balkenbreite + "%").set("height", "100%")
                .set("background", farbe).set("border-radius", "999px");
        Div balken = new Div(fuellung);
        balken.getStyle().set("height", "8px").set("background", "var(--readly-rahmen)")
                .set("border-radius", "999px").set("overflow", "hidden");
        balken.getElement().setAttribute("aria-hidden", "true");
        var prozentFormat = java.text.NumberFormat.getNumberInstance(Locale.GERMAN);
        prozentFormat.setMaximumFractionDigits(1);
        Span details = new Span(prozentFormat.format(anteil) + "% der Punkte · " + anzahl + " Abzeichen");
        details.getStyle().set("color", "var(--readly-text-sekundaer)").set("font-size", "0.8rem");
        Div kategorie = new Div(zeile, balken, details);
        kategorie.getStyle().set("display", "flex").set("flex-direction", "column").set("gap", "6px");
        return kategorie;
    }

}
