//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.views;

import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.softwareprojekt.gruppe8.tagebuch.service.TagebuchService;
import com.softwareprojekt.gruppe8.tagebuch.service.TagebuchService.GelesenesBuch;
import com.softwareprojekt.gruppe8.tagebuch.service.BelohnungService;
import com.softwareprojekt.gruppe8.tagebuch.service.BelohnungService.BelohnungsAnzeige;
import com.vaadin.flow.router.QueryParameters;
import java.util.stream.Collectors;
import com.softwareprojekt.gruppe8.tagebuch.service.TagebuchService.KalenderBuch;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.router.RouterLink;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

// Zeigt die persönliche Leseaktivität als Monats- oder Jahreskalender.
final class LesekalenderView extends VerticalLayout {

    private static final DateTimeFormatter MONAT_FORMAT = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.GERMAN);
    private static final DateTimeFormatter DATUM_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final String[] WOCHENTAGE = {"Mo", "Di", "Mi", "Do", "Fr", "Sa", "So"};
    private final TagebuchService tagebuchService;
    private final BelohnungService belohnungService;
    private final AuthenticatedUser authenticatedUser;
    private final Div inhalt = new Div();
    private final Select<String> ansicht = new Select<>();
    private final Button zurueck = new Button("‹");
    private final Button weiter = new Button("›");
    private final Span zeitraum = new Span();
    private YearMonth monat = YearMonth.now();
    private Long angezeigterBenutzerId;

    // Initialisiert den Kalender mit der Monatsansicht.
    LesekalenderView(TagebuchService tagebuchService, AuthenticatedUser authenticatedUser, BelohnungService belohnungService) {
        this.tagebuchService = tagebuchService;
        this.belohnungService = belohnungService;
        this.authenticatedUser = authenticatedUser;
        setWidthFull();
        setPadding(false);
        getStyle().set("min-width", "0");
        H2 titel = new H2("Lesekalender");
        titel.getStyle().set("font-family", "var(--readly-schrift-ueberschrift)").set("margin-bottom", "0");
        Paragraph beschreibung = new Paragraph("Entdecke deine Leseaktivität.");
        beschreibung.getStyle().set("margin", "0").set("color", "var(--readly-text-sekundaer)");
        ansicht.setItems("Monatsübersicht", "Jahresübersicht");
        ansicht.setValue("Monatsübersicht");
        zurueck.getElement().setAttribute("aria-label", "Vorheriger Zeitraum");
        weiter.getElement().setAttribute("aria-label", "Nächster Zeitraum");
        zeitraum.getStyle().set("font-weight", "600").set("min-width", "125px").set("text-align", "center");
        HorizontalLayout navigation = new HorizontalLayout(zurueck, zeitraum, weiter);
        navigation.setAlignItems(Alignment.CENTER);
        Button heute = new Button("Heute", event -> {
            monat = YearMonth.now();
            ladeKalender();
        });
        HorizontalLayout auswahl = new HorizontalLayout(ansicht, navigation, heute);
        auswahl.setWidthFull();
        auswahl.setAlignItems(Alignment.CENTER);
        auswahl.getStyle().set("flex-wrap", "wrap");
        inhalt.setWidthFull();
        add(titel, beschreibung, auswahl, inhalt);
        ansicht.addValueChangeListener(event -> ladeKalender());
        zurueck.addClickListener(event -> wechsleZeitraum(-1));
        weiter.addClickListener(event -> wechsleZeitraum(1));
        ladeKalender();
    }

    // Prüft, ob die Jahresansicht ausgewählt ist.
    private boolean istJahresansicht() {
        return "Jahresübersicht".equals(ansicht.getValue());
    }

    // Wechselt zwischen Zeiträumen, ohne zukünftige Monate auszuwählen.
    private void wechsleZeitraum(int richtung) {
        YearMonth ziel = istJahresansicht() ? monat.plusYears(richtung) : monat.plusMonths(richtung);
        YearMonth aktuell = YearMonth.now();
        if (istJahresansicht() && ziel.getYear() == aktuell.getYear() && ziel.isAfter(aktuell)) ziel = aktuell;
        if (!ziel.isAfter(aktuell) && ziel.getYear() >= 1) {
            monat = ziel;
            ladeKalender();
        }
    }

    // Lädt alle Kalenderdaten für einen geprüften Benutzer mit einer Gruppenabfrage.
    private void ladeKalender() {
        inhalt.removeAll();
        User benutzer = authenticatedUser.get().orElse(null);
        if (benutzer == null || benutzer.getId() == null) {
            angezeigterBenutzerId = null;
            inhalt.add(new Paragraph("Bitte melde dich an."));
            return;
        }
        if (!Objects.equals(angezeigterBenutzerId, benutzer.getId())) {
            monat = YearMonth.now();
            angezeigterBenutzerId = benutzer.getId();
        }
        YearMonth aktuell = YearMonth.now();
        if (monat.isAfter(aktuell)) monat = aktuell;
        boolean jahr = istJahresansicht();
        zeitraum.setText(jahr ? String.valueOf(monat.getYear()) : monat.format(MONAT_FORMAT));
        zurueck.setEnabled(jahr ? monat.getYear() > 1 : monat.isAfter(YearMonth.of(1, 1)));
        weiter.setEnabled(jahr ? monat.getYear() < aktuell.getYear() : monat.isBefore(aktuell));
        LocalDate start = jahr ? LocalDate.of(monat.getYear(), 1, 1) : monat.atDay(1);
        LocalDate ende = jahr ? LocalDate.of(monat.getYear(), 12, 31) : monat.atEndOfMonth();
        try {
            List<KalenderBuch> daten = tagebuchService.findeKalenderBuecher(benutzer.getId(), start, ende);
            List<GelesenesBuch> abschluesse = tagebuchService.findeGeleseneBuecher(benutzer.getId(), start, ende);
            inhalt.add(erstelleKennzahlen(daten, abschluesse.size()));
            List<BelohnungsAnzeige> belohnungen = belohnungService.findeAnzeigenImZeitraum(benutzer.getId(), start, ende);
            if (jahr) inhalt.add(erstelleJahreskalender(daten, belohnungen, abschluesse));
            else inhalt.add(erstelleMonatskalender(daten, belohnungen, abschluesse));
            Span legende = new Span("Je dunkler die Farbe, desto mehr gelesene Seiten");
            legende.getStyle().set("font-size", "0.85rem").set("color", "var(--readly-text-sekundaer)");
            inhalt.add(legende);
        } catch (RuntimeException exception) {
            inhalt.removeAll();
            inhalt.add(new Paragraph("Der Lesekalender konnte nicht geladen werden."));
        }
    }

    // Zeigt Seiten, aktive Lesetage und abgeschlossene Bücher im Zeitraum.
    private Div erstelleKennzahlen(List<KalenderBuch> daten, long abgeschlossene) {
        Div kennzahlen = new Div();
        kennzahlen.getStyle().set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(150px, 1fr))")
                .set("gap", "12px").set("margin-bottom", "16px");
        kennzahlen.add(erstelleKennzahl("Gelesene Seiten", daten.stream().mapToLong(KalenderBuch::seiten).sum()),
                erstelleKennzahl("Lesetage", daten.stream().map(KalenderBuch::datum).distinct().count()),
                erstelleKennzahl("Abgeschlossene Bücher", abgeschlossene));
        return kennzahlen;
    }

    // Erstellt eine kompakte Kennzahlenkarte im Readly-Design.
    private Div erstelleKennzahl(String label, long wert) {
        Div karte = erstelleKarte();
        Span zahl = new Span(String.format(Locale.GERMAN, "%,d", wert));
        zahl.getStyle().set("display", "block").set("font-size", "1.6rem").set("font-weight", "600")
                .set("color", "var(--readly-primaer)");
        karte.add(zahl, new Span(label));
        return karte;
    }

    // Ordnet alle Einträge nach Kalendertag und zeigt die Seiten je Buch an.
    private Div erstelleMonatskalender(List<KalenderBuch> daten, List<BelohnungsAnzeige> belohnungen,
                                       List<GelesenesBuch> abschluesse) {
        Map<LocalDate, List<BelohnungsAnzeige>> erfolge = belohnungen.stream().collect(Collectors.groupingBy(BelohnungsAnzeige::datum));
        Map<LocalDate, List<GelesenesBuch>> fertigeBuecher = abschluesse.stream().collect(Collectors.groupingBy(GelesenesBuch::datum));
        Map<LocalDate, List<KalenderBuch>> tage = new LinkedHashMap<>();
        for (KalenderBuch buch : daten) tage.computeIfAbsent(buch.datum(), tag -> new ArrayList<>()).add(buch);
        Div raster = new Div();
        raster.getStyle().set("display", "grid").set("grid-template-columns", "repeat(7, minmax(0, 1fr))")
                .set("gap", "6px").set("min-width", "700px");
        for (String tag : WOCHENTAGE) {
            Span kopf = new Span(tag);
            kopf.getStyle().set("text-align", "center").set("font-weight", "600");
            raster.add(kopf);
        }
        for (int i = 1; i < monat.atDay(1).getDayOfWeek().getValue(); i++) raster.add(new Div());
        for (int tag = 1; tag <= monat.lengthOfMonth(); tag++) {
            LocalDate datum = monat.atDay(tag);
            List<KalenderBuch> buecher = tage.getOrDefault(datum, List.of());
            long seiten = buecher.stream().mapToLong(KalenderBuch::seiten).sum();
            Div zelle = erstelleKarte();
            zelle.getStyle().set("padding", "8px").set("min-height", "94px");
            List<GelesenesBuch> heuteFertig = fertigeBuecher.getOrDefault(datum, List.of());
            if (seiten > 0) zelle.getStyle().set("background", aktivitaetsfarbe(seiten));
            if (!heuteFertig.isEmpty()) zelle.getStyle().set("border-bottom", "3px solid var(--lumo-success-color)");
            if (datum.equals(LocalDate.now())) zelle.getStyle().set("outline", "2px solid var(--readly-primaer)").set("outline-offset", "-2px");
            List<BelohnungsAnzeige> tageserfolge = erfolge.getOrDefault(datum, List.of());
            Button zahl = new Button(String.valueOf(tag), event -> zeigeTagesdetails(datum, buecher, heuteFertig, tageserfolge));
            zahl.getStyle().set("font-weight", "600").set("background", "transparent")
                    .set("color", "var(--readly-text)").set("padding", "0").set("min-width", "28px").set("margin", "0");
            zahl.getElement().setAttribute("aria-label", datum.format(DATUM_FORMAT) + " – Tagesdetails öffnen");
            zelle.add(zahl);
            if (seiten > 0 || !heuteFertig.isEmpty()) {
                Span summe = new Span(seiten > 0 ? seiten + (seiten == 1 ? " Seite" : " Seiten") : "Keine Leseeinträge");
                summe.getStyle().set("display", "block").set("font-weight", "600").set("font-size", "0.82rem");
                zelle.add(summe);
                Div cover = erstelleCoverZeile();
                for (KalenderBuch buch : buecher) {
                    Div vorschau = erstelleBuchvorschau(buch, "38px");
                    if (heuteFertig.stream().anyMatch(b -> Objects.equals(b.buchId(), buch.buchId()))) {
                        Span fertig = new Span("✓");
                        fertig.getElement().setAttribute("title", "Buch abgeschlossen");
                        fertig.getStyle().set("color", "var(--lumo-success-text-color)");
                        vorschau.add(fertig);
                    }
                    cover.add(vorschau);
                }
                for (GelesenesBuch buch : heuteFertig) {
                    if (buecher.stream().noneMatch(b -> Objects.equals(b.buchId(), buch.buchId()))) {
                        Span fertig = new Span("✓");
                        fertig.getStyle().set("color", "var(--lumo-success-text-color)").set("font-weight", "600");
                        fertig.getElement().setAttribute("aria-label", "Buch abgeschlossen");
                        Div vorschau = new Div(erstelleBuchlink(buch.buchId(), buch.titel(), buch.coverUrl(), "38px"), fertig);
                        vorschau.getStyle().set("text-align", "center");
                        vorschau.getElement().setAttribute("title", buch.titel() + " – abgeschlossen ");
                        cover.add(vorschau);
                    }
                }
                zelle.add(cover);
            }
            if (!tageserfolge.isEmpty()) zelle.add(erstelleErfolgszeile(tageserfolge));
            raster.add(zelle);
        }
        Div rahmen = new Div(raster);
        rahmen.setWidthFull();
        rahmen.getStyle().set("overflow-x", "auto");
        return rahmen;
    }

    // Öffnet die bereits geladenen Details eines Tages ohne zusätzliche Datenbankabfrage.
    private void zeigeTagesdetails(LocalDate datum, List<KalenderBuch> buecher, List<GelesenesBuch> abschluesse,
                                   List<BelohnungsAnzeige> belohnungen) {
        User aktuell = authenticatedUser.get().orElse(null);
        if (aktuell == null || !Objects.equals(angezeigterBenutzerId, aktuell.getId())) {
            ladeKalender();
            return;
        }
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(datum.format(DateTimeFormatter.ofPattern("d. MMMM yyyy", Locale.GERMAN)));
        dialog.setWidth("min(620px, 94vw)");
        VerticalLayout details = new VerticalLayout();
        details.setPadding(false);
        details.add(new H3(buecher.stream().mapToLong(KalenderBuch::seiten).sum() + " gelesene Seiten"));
        if (buecher.isEmpty()) details.add(new Paragraph("Keine Leseeinträge an diesem Tag."));
        for (KalenderBuch buch : buecher) {
            RouterLink cover = erstelleBuchlink(buch.buchId(), buch.titel(), buch.coverUrl(), "44px");
            boolean abgeschlossen = abschluesse.stream().anyMatch(b -> Objects.equals(b.buchId(), buch.buchId()));
            RouterLink text = new RouterLink(buch.titel() + " · " + buch.seiten() + " Seiten"
                    + (abgeschlossen ? " · ✓ Abgeschlossen" : ""), TagebuchBuchDetailView.class, buch.buchId());
            HorizontalLayout zeile = new HorizontalLayout(cover, text);
            zeile.setAlignItems(Alignment.CENTER);
            details.add(zeile);
        }
        // Ein Buch mit Leseeintrag und Abschluss am selben Tag erscheint nur einmal.
        List<GelesenesBuch> nurAbschluesse = abschluesse.stream()
                .filter(b -> buecher.stream().noneMatch(e -> Objects.equals(e.buchId(), b.buchId())))
                .toList();
        if (!nurAbschluesse.isEmpty()) details.add(new H3("Abgeschlossene Bücher"));
        for (GelesenesBuch buch : nurAbschluesse) {
            RouterLink link = new RouterLink("✓ " + buch.titel() + " abgeschlossen", TagebuchBuchDetailView.class, buch.buchId());
            RouterLink cover = erstelleBuchlink(buch.buchId(), buch.titel(), buch.coverUrl(), "44px");
            HorizontalLayout zeile = new HorizontalLayout(cover, link);
            zeile.setAlignItems(Alignment.CENTER);
            details.add(zeile);
        }
        if (!belohnungen.isEmpty()) {
            details.add(new H3("Erhaltene Belohnungen"));
            for (BelohnungsAnzeige b : belohnungen) {
                RouterLink link = new RouterLink(belohnungService.belohnungsSymbol(b) + " " + b.anzeigename() + " · +" + b.punkte() + " Punkte", ChallengeView.class);
                link.setQueryParameters(QueryParameters.simple(Map.of("tab", "erfolge", "erfolg", b.schluessel())));
                details.add(link);
            }
        }
        dialog.add(details);
        dialog.getFooter().add(new Button("Schließen", event -> dialog.close()));
        // Schließt das Fenster auch bei der Navigation zu einer Buch- oder Erfolgsseite.
        add(dialog);
        dialog.addOpenedChangeListener(event -> {
            if (!event.isOpened()) remove(dialog);
        });
        dialog.open();
    }

    // Zeigt zwölf kompakte Heatmaps mit Tagessummen und verlinkten Erfolgen.
    private Div erstelleJahreskalender(List<KalenderBuch> daten, List<BelohnungsAnzeige> belohnungen,
                                       List<GelesenesBuch> abschluesse) {
        Map<YearMonth, List<GelesenesBuch>> fertig = abschluesse.stream()
                .collect(Collectors.groupingBy(b -> YearMonth.from(b.datum())));
        Map<YearMonth, List<BelohnungsAnzeige>> erfolge = belohnungen.stream()
                .collect(Collectors.groupingBy(b -> YearMonth.from(b.datum())));
        Map<YearMonth, List<KalenderBuch>> monate = new LinkedHashMap<>();
        for (KalenderBuch buch : daten) monate.computeIfAbsent(YearMonth.from(buch.datum()), m -> new ArrayList<>()).add(buch);
        Div raster = new Div();
        raster.getStyle().set("display", "grid").set("grid-template-columns", "repeat(auto-fit, minmax(240px, 1fr))")
                .set("gap", "12px");
        for (int i = 1; i <= 12; i++) {
            YearMonth kalendermonat = YearMonth.of(monat.getYear(), i);
            List<KalenderBuch> buecher = monate.getOrDefault(kalendermonat, List.of());
            Div karte = erstelleKarte();
            H3 titel = new H3(kalendermonat.format(DateTimeFormatter.ofPattern("MMMM", Locale.GERMAN)));
            titel.getStyle().set("margin", "0 0 6px");
            long seiten = buecher.stream().mapToLong(KalenderBuch::seiten).sum();
            karte.add(titel, new Span(seiten + " Seiten"));
            Map<LocalDate, Long> tagessummen = new LinkedHashMap<>();
            for (KalenderBuch buch : buecher) {
                tagessummen.merge(buch.datum(), buch.seiten(), Long::sum);
            }
            List<BelohnungsAnzeige> monatserfolge = erfolge.getOrDefault(kalendermonat, List.of());
            List<GelesenesBuch> monatsabschluesse = fertig.getOrDefault(kalendermonat, List.of());
            karte.add(erstelleMinikalender(kalendermonat, tagessummen, monatserfolge, monatsabschluesse));
            int anzahl = monatsabschluesse.size();
            karte.add(new Span(anzahl + (anzahl == 1 ? " Buch abgeschlossen" : " Bücher abgeschlossen")));
            // Die verlinkten Abzeichen bleiben sichtbar, ohne die Höhe der Kalenderzeilen zu verändern.
            if (!monatserfolge.isEmpty()) karte.add(erstelleErfolgszeile(monatserfolge));
            Button details = new Button("Monat öffnen", event -> {
                // Prüft vor der Navigation erneut die Identität des Benutzers.
                User aktuell = authenticatedUser.get().orElse(null);
                if (aktuell == null || !Objects.equals(angezeigterBenutzerId, aktuell.getId())) {
                    ladeKalender();
                    return;
                }
                monat = kalendermonat;
                ansicht.setValue("Monatsübersicht");
            });
            details.setEnabled(!kalendermonat.isAfter(YearMonth.now()));
            details.getStyle().set("margin-top", "8px");
            karte.add(details);
            raster.add(karte);
        }
        return raster;
    }

    // Zeichnet feste Tagesfelder mit getrennten Markierungen für Abschlüsse und Belohnungen.
    private Div erstelleMinikalender(YearMonth wert, Map<LocalDate, Long> tagessummen,
                                     List<BelohnungsAnzeige> belohnungen, List<GelesenesBuch> abschluesse) {
        Map<LocalDate, List<BelohnungsAnzeige>> erfolge = belohnungen.stream().collect(Collectors.groupingBy(BelohnungsAnzeige::datum));
        Map<LocalDate, List<GelesenesBuch>> fertig = abschluesse.stream().collect(Collectors.groupingBy(GelesenesBuch::datum));
        Div raster = new Div();
        raster.getStyle().set("display", "grid").set("grid-template-columns", "repeat(7, minmax(0, 1fr))")
                .set("grid-template-rows", "auto repeat(6, 32px)").set("gap", "3px").set("margin", "10px 0");
        for (String tag : WOCHENTAGE) {
            Span kopf = new Span(tag);
            kopf.getStyle().set("font-size", "0.65rem").set("text-align", "center");
            raster.add(kopf);
        }
        for (int i = 1; i < wert.atDay(1).getDayOfWeek().getValue(); i++) raster.add(new Div());
        for (int tag = 1; tag <= wert.lengthOfMonth(); tag++) {
            LocalDate datum = wert.atDay(tag);
            long summe = tagessummen.getOrDefault(datum, 0L);
            List<GelesenesBuch> tagesabschluesse = fertig.getOrDefault(datum, List.of());
            List<BelohnungsAnzeige> tageserfolge = erfolge.getOrDefault(datum, List.of());
            Span zahl = new Span(String.valueOf(tag));
            Div zelle = new Div(zahl);
            zelle.getStyle().set("text-align", "center").set("font-size", "0.7rem")
                    .set("border-radius", "4px").set("height", "32px").set("box-sizing", "border-box")
                    .set("display", "flex").set("flex-direction", "column").set("align-items", "center")
                    .set("justify-content", "center").set("line-height", "1.1")
                    .set("background", aktivitaetsfarbe(summe));
            if (!tagesabschluesse.isEmpty() || !tageserfolge.isEmpty()) {
                Div marker = new Div();
                marker.getStyle().set("display", "flex").set("gap", "2px").set("justify-content", "center");
                if (!tagesabschluesse.isEmpty()) {
                    Span haken = new Span("✓");
                    haken.getStyle().set("color", "var(--lumo-success-text-color)").set("font-weight", "700");
                    marker.add(haken);
                    zelle.getStyle().set("border-bottom", "2px solid var(--lumo-success-color)");
                }
                if (!tageserfolge.isEmpty()) {
                    Span punkt = new Span("•");
                    punkt.getStyle().set("color", "var(--readly-primaer)").set("font-weight", "700");
                    marker.add(punkt);
                }
                zelle.add(marker);
            }
            String tooltip = datum.format(DATUM_FORMAT) + ": " + summe + " gelesene Seiten";
            if (!tagesabschluesse.isEmpty()) tooltip += " · Abgeschlossen: " + tagesabschluesse.stream()
                    .map(GelesenesBuch::titel).collect(Collectors.joining(", "));
            if (!tageserfolge.isEmpty()) tooltip += " · " + tageserfolge.size() + " Belohnung(en)";
            zelle.getElement().setAttribute("title", tooltip);
            raster.add(zelle);
        }
        return raster;
    }

    // Verlinkt jede vergebene Belohnung mit ihrem eindeutigen Eintrag im Erfolgsverlauf.
    private Div erstelleErfolgszeile(List<BelohnungsAnzeige> belohnungen) {
        Div zeile = new Div();
        zeile.getStyle().set("display", "flex").set("flex-wrap", "wrap")
                .set("justify-content", "center").set("gap", "3px").set("margin-top", "4px");
        for (BelohnungsAnzeige b : belohnungen) {
            RouterLink link = new RouterLink(belohnungService.belohnungsSymbol(b), ChallengeView.class);
            link.setQueryParameters(QueryParameters.simple(Map.of("tab", "erfolge", "erfolg", b.schluessel())));
            String text = b.anzeigename() + (b.challengeTitel() == null ? "" : " · " + b.challengeTitel()) + " · " + b.datum().format(DATUM_FORMAT) + " · +" + b.punkte() + " Punkte";
            link.getElement().setAttribute("title", text);
            link.getElement().setAttribute("aria-label", text + " – Erfolg ansehen");
            link.getStyle().set("text-decoration", "none").set("font-size", istJahresansicht() ? "0.8rem" : "1.1rem");
            zeile.add(link);
        }
        return zeile;
    }

    // Stuft die Aktivität mit der vorhandenen Readly-Farbe ab.
    private String aktivitaetsfarbe(long seiten) {
        if (seiten <= 0) return "var(--readly-hintergrund)";
        int anteil = seiten < 20 ? 8 : seiten < 50 ? 15 : seiten < 100 ? 23 : 32;
        return "color-mix(in srgb, var(--readly-primaer) " + anteil + "%, var(--readly-flaeche))";
    }

    // Erstellt eine klickbare Buchvorschau mit der dokumentierten Seitenzahl.
    private Div erstelleBuchvorschau(KalenderBuch buch, String breite) {
        Div vorschau = new Div();
        vorschau.getStyle().set("display", "flex").set("flex-direction", "column").set("align-items", "center")
                .set("max-width", "100%");
        RouterLink link = erstelleBuchlink(buch.buchId(), buch.titel(), buch.coverUrl(), breite);
        Span seiten = new Span(buch.seiten() + " S.");
        seiten.getStyle().set("font-size", "0.72rem").set("white-space", "nowrap");
        vorschau.add(link, seiten);
        return vorschau;
    }

    // Verwendet dieselbe Detailroute für Kalender und Bücherarchiv.
    static RouterLink erstelleBuchlink(Long buchId, String titel, String coverUrl, String breite) {
        String ersatz = "/images/cover-placeholder.png";
        Image cover = new Image(coverUrl == null || coverUrl.isBlank() ? ersatz : coverUrl, "Buchcover: " + titel);
        cover.getStyle().set("display", "block").set("width", "100%").set("aspect-ratio", "2 / 3")
                .set("object-fit", "contain").set("border-radius", "5px").set("background", "var(--readly-hintergrund)");
        cover.getElement().setAttribute("loading", "lazy");
        cover.getElement().setAttribute("onerror", "this.onerror=null;this.src='/images/cover-placeholder.png';");
        RouterLink link = new RouterLink("", TagebuchBuchDetailView.class, buchId);
        link.getElement().appendChild(cover.getElement());
        link.getElement().setAttribute("title", titel + " – Tagebucheinträge ansehen");
        link.getElement().setAttribute("aria-label", titel + " – Tagebucheinträge ansehen");
        link.getStyle().set("display", "block").set("width", breite).set("max-width", "100%");
        return link;
    }

    // Ordnet die Cover platzsparend an und erlaubt bei Bedarf einen Umbruch.
    private Div erstelleCoverZeile() {
        Div zeile = new Div();
        zeile.getStyle().set("display", "flex").set("flex-wrap", "wrap").set("gap", "6px").set("margin-top", "6px");
        return zeile;
    }

    // Erstellt eine Karte mit den bestehenden Readly-Designvariablen.
    static Div erstelleKarte() {
        Div karte = new Div();
        karte.getStyle().set("background", "var(--readly-flaeche)").set("border", "1px solid var(--readly-rahmen)")
                .set("border-radius", "12px").set("padding", "14px").set("min-width", "0")
                .set("box-sizing", "border-box").set("overflow-wrap", "anywhere");
        return karte;
    }
}
