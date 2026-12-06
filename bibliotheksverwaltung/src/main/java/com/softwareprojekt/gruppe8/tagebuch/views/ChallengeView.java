//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.views;

import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.softwareprojekt.gruppe8.tagebuch.service.BelohnungService.BelohnungsAnzeige;
import com.softwareprojekt.gruppe8.tagebuch.domain.ChallengeTeilnahme;
import com.softwareprojekt.gruppe8.tagebuch.domain.ChallengeTyp;
import com.softwareprojekt.gruppe8.tagebuch.domain.Lesechallenge;
import com.softwareprojekt.gruppe8.tagebuch.service.BelohnungService;
import com.softwareprojekt.gruppe8.tagebuch.service.ChallengeService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.softwareprojekt.gruppe8.tagebuch.domain.TeilnahmeStatus;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Locale;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Route(value = "challenges", layout = MainLayout.class)
@Menu(title = "Lesechallenges", order = 220)
@PermitAll
public class ChallengeView extends VerticalLayout implements com.vaadin.flow.router.BeforeEnterObserver {

    private static final DateTimeFormatter DATUM_FORMAT =
            DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final ChallengeService challengeService;
    private final BelohnungService belohnungService;
    private final AuthenticatedUser authenticatedUser;
    private final VerticalLayout inhalt = new VerticalLayout();
    private final Tab challengesTab = new Tab("Challenges");
    private final Tab erfolgeTab = new Tab("Meine Erfolge");

    private final Tab abzeichenTab = new Tab("Abzeichen");
    private final Tabs tabs = new Tabs(challengesTab, erfolgeTab, abzeichenTab);

    private boolean abgeschlosseneAnzeigen = false;
    private int erfolgeZeitraum = 0;
    private YearMonth erfolgeMonat = YearMonth.now();
    private LocalDate erfolgeTag;

    // Initialisiert ChallengeView.
    public ChallengeView(ChallengeService challengeService,
                         BelohnungService belohnungService,
                         AuthenticatedUser authenticatedUser) {
        this.challengeService = challengeService;
        this.belohnungService = belohnungService;
        this.authenticatedUser = authenticatedUser;

        VerticalLayout seitenContainer = erstelleSeitenContainer();

        H1 titel = new H1("Lesechallenges");
        titel.getStyle()
                .set("font-family", "var(--readly-schrift-ueberschrift)")
                .set("color", "var(--readly-text)")
                .set("margin", "0");

        Paragraph beschreibung = new Paragraph(
                "Nimm an Lesechallenges teil und entdecke deine Erfolge.");
        beschreibung.getStyle()
                .set("color", "var(--readly-text-sekundaer)")
                .set("margin", "0");

        tabs.setWidthFull();
        tabs.addSelectedChangeListener(event -> ladeAktivenTab());

        inhalt.setWidthFull();
        inhalt.setPadding(false);
        inhalt.setSpacing(true);

        seitenContainer.add(titel, beschreibung, tabs, inhalt);
        ladeAktivenTab();
    }

    // Öffnet den gewünschten Haupttab bei direkter Navigation.
    @Override
    public void beforeEnter(com.vaadin.flow.router.BeforeEnterEvent event) {
        String tab = event.getLocation().getQueryParameters().getParameters()
                .getOrDefault("tab", List.of("challenges")).stream().findFirst().orElse("challenges");
        tabs.setSelectedTab(switch (tab) {
            case "erfolge" -> erfolgeTab;
            case "abzeichen" -> abzeichenTab;
            default -> challengesTab;
        });
        ladeAktivenTab();
    }

    // Platziert die Aktualisierung rechts neben der Navigation.
    private HorizontalLayout erstelleWerkzeugleiste(Tabs navigation) {
        Button aktualisieren = new Button("Aktualisieren", event -> ladeAktivenTab());
        aktualisieren.getStyle().set("color", "var(--readly-primaer)").set("margin-inline-start", "auto");
        navigation.setWidth(null);
        navigation.getStyle().set("min-width", "0").set("max-width", "100%");
        HorizontalLayout zeile = new HorizontalLayout(navigation, aktualisieren);
        zeile.setWidthFull();
        zeile.setAlignItems(Alignment.CENTER);
        zeile.getStyle().set("flex-wrap", "wrap");
        return zeile;
    }

    // Lädt die vollständige Sammlung der Leseserie-Abzeichen.
    private void ladeAbzeichen(User benutzer) {
        Button aktualisieren = new Button("Aktualisieren", event -> ladeAktivenTab());
        aktualisieren.getStyle().set("color", "var(--readly-primaer)").set("margin-inline-start", "auto");
        HorizontalLayout zeile = new HorizontalLayout(aktualisieren);
        zeile.setWidthFull();
        inhalt.add(zeile);
        try {
            belohnungService.pruefeLeseserie(benutzer.getId());
            zeigeLeseserieAbzeichen(belohnungService.findeAlleAnzeigen(benutzer.getId()));
        } catch (RuntimeException exception) {
            zeigeFehler("Abzeichen konnten nicht geladen werden: " + exception.getMessage());
        }
    }

    // Zeigt die erhaltenen Abzeichen direkt im Kalenderfeld.
    private Div erstelleKalenderfeld(Button navigation, List<BelohnungsAnzeige> belohnungen) {
        Div feld = new Div(navigation);
        feld.getStyle().set("min-width", "0").set("border", "1px solid var(--readly-rahmen)")
                .set("border-radius", "8px").set("padding", "4px");
        Div symbole = new Div();
        symbole.getStyle().set("display", "flex").set("flex-wrap", "wrap").set("justify-content", "center").set("gap", "4px");
        for (BelohnungsAnzeige belohnung : belohnungen) {
            String name = belohnung.name();
            if (name == null || name.isBlank()) continue;
            Component symbol = new Span(abzeichenSymbol(name));
            String beschreibung = name + " – " + belohnung.datum().format(DATUM_FORMAT);
            symbol.getElement().setAttribute("title", beschreibung);
            symbol.getElement().setAttribute("aria-label", beschreibung);
            symbole.add(symbol);
        }
        feld.add(symbole);
        return feld;
    }

    // Aktiven Tab
    private void ladeAktivenTab() {
        inhalt.removeAll();
        User benutzer = authenticatedUser.get().orElse(null);
        if (benutzer == null) {
            inhalt.add(new Paragraph("Bitte melde dich an."));
            return;
        }


        try {
            if (challengeService.pruefeAbschluesse(benutzer.getId()) > 0) zeigeErfolg("Challenge abgeschlossen! Belohnung erhalten.");
        } catch (RuntimeException e) { zeigeFehler(e.getMessage()); }
        if (erfolgeTab.isSelected()) {
            ladeErfolge(benutzer);
        } else if (abzeichenTab.isSelected()) {
            ladeAbzeichen(benutzer);
        } else {
            ladeChallenges(benutzer);
        }
    }

    // Zeigt die Untertabs und lädt die ausgewählte Challenge-Liste
    private void ladeChallenges(User benutzer) {
        Tab aktive = new Tab("Aktive Challenges");
        Tab abgeschlossene = new Tab("Abgeschlossene Challenges");
        Tabs untertabs = new Tabs(aktive, abgeschlossene);
        untertabs.setWidthFull();
        untertabs.setSelectedTab(abgeschlosseneAnzeigen ? abgeschlossene : aktive);
        VerticalLayout liste = new VerticalLayout();
        liste.setPadding(false);
        liste.setWidthFull();
        untertabs.addSelectedChangeListener(event -> {
            abgeschlosseneAnzeigen = event.getSelectedTab() == abgeschlossene;
            ladeAktivenTab();
        });
        inhalt.add(erstelleWerkzeugleiste(untertabs), liste);
        ladeChallengeListe(benutzer, liste);
    }

    // Lädt verfügbare Challenges und die persönliche Teilnahmehistorie.
    private void ladeChallengeListe(User benutzer, VerticalLayout liste) {
        liste.removeAll();
        try {
            challengeService.findeChallengeAnzeigen(benutzer.getId(), abgeschlosseneAnzeigen)
                    .forEach(c -> liste.add(erstelleChallengeKarte(benutzer, c.challenge(), c.status())));
            if (liste.getComponentCount() == 0) {
                liste.add(new Paragraph(abgeschlosseneAnzeigen
                        ? "Du hast noch keine abgeschlossenen Challenges."
                        : "Derzeit sind keine Lesechallenges verfügbar."));
            }
        } catch (RuntimeException exception) {
            zeigeFehler("Challenges konnten nicht geladen werden: " + exception.getMessage());
        }
    }


    // Einzelne challenge anzeigen
    private Div erstelleChallengeKarte(User benutzer,
                                       Lesechallenge challenge,
                                       TeilnahmeStatus status) {
        Div karte = erstelleKarte();

        H3 titel = new H3(challenge.getTitel());
        titel.getStyle()
                .set("font-family", "var(--readly-schrift-ueberschrift)")
                .set("margin", "0 0 8px 0");
        karte.add(titel);

        Span typ = new Span(typBezeichnung(challenge.getTyp()));
        typ.getStyle().set("color", "var(--readly-text-sekundaer)");
        karte.add(typ);

        if (challenge.getBeschreibung() != null && !challenge.getBeschreibung().isBlank()) {
            karte.add(new Paragraph(challenge.getBeschreibung()));
        }

        karte.add(new Paragraph("Zeitraum: "
                + challenge.getStartdatum().format(DATUM_FORMAT)
                + " – " + challenge.getEnddatum().format(DATUM_FORMAT)));

        String einheit = challenge.getTyp() == ChallengeTyp.TAEGLICHE_CHALLENGE
                ? " Seiten pro Tag" : " Bücher";
        karte.add(new Paragraph("Ziel: " + challenge.getZielWert() + einheit
                + " | Belohnung: " + challenge.getBelohnungPunkte() + " Punkte"));

        if (challenge.getAbzeichenName() != null && !challenge.getAbzeichenName().isBlank()) {
            HorizontalLayout abzeichen = new HorizontalLayout(
                    new Span(abzeichenSymbol(challenge.getAbzeichenName())),
                    new Span("Abzeichen: " + challenge.getAbzeichenName()));
            abzeichen.setAlignItems(Alignment.CENTER);
            karte.add(abzeichen);
        }

        if (status == TeilnahmeStatus.ABGESCHLOSSEN) {
            Span erfolg = new Span("Erfolgreich abgeschlossen – Belohnung erhalten");
            erfolg.getStyle().set("color", "var(--lumo-success-text-color)");
            karte.add(erfolg);
        } else if (!challengeService.istVerfuegbar(challenge, LocalDate.now())) {
            boolean abgelaufen = challenge.getEnddatum() != null
                    && challenge.getEnddatum().isBefore(LocalDate.now());
            String text = status == TeilnahmeStatus.ABGEBROCHEN
                    ? "Teilnahme beendet – keine Belohnung"
                    : abgelaufen ? "Nicht erfolgreich abgeschlossen – Ziel nicht erreicht"
                    : "Challenge derzeit nicht verfügbar – keine Belohnung";
            Span hinweis = new Span(text);
            hinweis.getStyle().set("color", abgelaufen || status == TeilnahmeStatus.ABGEBROCHEN
                    ? "var(--lumo-error-text-color)" : "var(--readly-text-sekundaer)");
            karte.add(hinweis);
        } else if (status == TeilnahmeStatus.ABGEBROCHEN) {
            karte.add(new Span("Teilnahme beendet"));
            karte.add(new HorizontalLayout(erstelleTeilnahmeButton(benutzer, challenge, true)));
        } else if (status == TeilnahmeStatus.AKTIV) {
            Span teilnahme = new Span("Du nimmst bereits teil");
            teilnahme.getStyle().set("font-weight", "600")
                    .set("color", "var(--readly-primaer)");
            karte.add(teilnahme);
            zeigeFortschritt(karte, benutzer, challenge);
            Button beenden = new Button("Teilnahme beenden", event -> {
                var dialog = new com.vaadin.flow.component.confirmdialog.ConfirmDialog();
                dialog.setHeader("Teilnahme beenden?");
                dialog.setText("Deine Leseeinträge bleiben erhalten.");
                dialog.setCancelable(true);
                dialog.setCancelText("Abbrechen");
                dialog.setConfirmText("Teilnahme beenden");
                dialog.addConfirmListener(e -> {
                    try {
                        challengeService.aendereTeilnahmeStatus(pruefeAktuellenBenutzer(benutzer), challenge.getId(), TeilnahmeStatus.ABGEBROCHEN);
                        zeigeErfolg("Teilnahme erfolgreich beendet.");
                        ladeAktivenTab();
                    } catch (RuntimeException ex) { zeigeFehler(ex.getMessage()); }
                });
                dialog.open();
            });
            karte.add(beenden);
        } else {
            karte.add(new HorizontalLayout(erstelleTeilnahmeButton(benutzer, challenge, false)));
        }
        return karte;
    }

    // Erstellt die Schaltfläche für den erstmaligen oder erneuten Beitritt
    private Button erstelleTeilnahmeButton(User benutzer, Lesechallenge challenge,
                                           boolean erneut) {
        Button button = new Button(erneut ? "Erneut teilnehmen" : "Teilnehmen");
        button.getStyle()
                .set("background", "var(--readly-primaer)")
                .set("color", "white")
                .set("border-radius", "8px");
        button.addClickListener(event -> {
            try {
                ChallengeTeilnahme teilnahme = challengeService.treteChallengeBei(
                        pruefeAktuellenBenutzer(benutzer), challenge.getId());
                zeigeErfolg(teilnahme.getStatus() == TeilnahmeStatus.ABGESCHLOSSEN
                        ? "Challenge abgeschlossen! Belohnung erhalten."
                        : erneut ? "Du nimmst wieder an der Challenge teil!"
                        : "Du nimmst jetzt an der Challenge teil!");
                ladeAktivenTab();
            } catch (RuntimeException exception) {
                zeigeFehler("Teilnahme fehlgeschlagen: " + exception.getMessage());
            }
        });
        return button;
    }

    // Verhindert Aktionen aus einer Ansicht eines anderen Benutzers.
    private Long pruefeAktuellenBenutzer(User bisherigerBenutzer) {
        User aktuell = authenticatedUser.get().orElseThrow(() ->
                new org.springframework.security.access.AccessDeniedException("Bitte melde dich an."));
        if (!java.util.Objects.equals(aktuell.getId(), bisherigerBenutzer.getId())) {
            ladeAktivenTab();
            throw new org.springframework.security.access.AccessDeniedException("Benutzer gewechselt. Bitte wiederhole die Aktion.");
        }
        return aktuell.getId();
    }

    // Lesefortschritt
    private void zeigeFortschritt(Div karte, User benutzer, Lesechallenge challenge) {
        try {
            if (challenge.getTyp() == ChallengeTyp.TAEGLICHE_CHALLENGE) {
                var statistik = challengeService.berechneTaeglicheStatistik(
                        benutzer.getId(), challenge);
                karte.add(new Paragraph("Tagesziel erreicht an "
                        + statistik.erfolgreicheTage() + " von "
                        + statistik.vergangeneTage() + " vergangenen Tagen."));
                return;
            }

            var statistik = challengeService.berechneStatistik(benutzer, challenge);
            int ziel = challenge.getZielWert();
            int gelesen = statistik.geleseneBuecher() == null
                    ? 0 : statistik.geleseneBuecher();
            int prozent = challengeService.berechneFortschritt(gelesen, ziel);

            Span stand = new Span("Fortschritt: " + gelesen + " / " + ziel
                    + " Bücher (" + prozent + " %)");
            stand.getStyle().set("display", "block").set("margin-top", "12px");

            Div hintergrund = new Div();
            hintergrund.setWidthFull();
            hintergrund.setHeight("10px");
            hintergrund.getStyle()
                    .set("background", "var(--readly-rahmen)")
                    .set("border-radius", "8px")
                    .set("overflow", "hidden");

            Div fortschritt = new Div();
            fortschritt.setWidth(prozent + "%");
            fortschritt.setHeight("100%");
            fortschritt.getStyle().set("background", "var(--readly-primaer)");
            hintergrund.add(fortschritt);
            karte.add(stand, hintergrund);
        } catch (RuntimeException exception) {
            karte.add(new Paragraph("Fortschritt momentan nicht verfügbar."));
        }
    }

    // Lädt die Belohnungen und zeigt die gewählte Kalenderansicht an
    private void ladeErfolge(User benutzer) {
        try {
            belohnungService.pruefeLeseserie(benutzer.getId());
            List<BelohnungsAnzeige> belohnungen = belohnungService.findeAlleAnzeigen(benutzer.getId());
            Tab gesamt = new Tab("Gesamt");
            Tab jahr = new Tab("Jahr");
            Tab monat = new Tab("Monat");
            Tabs zeitraum = new Tabs(gesamt, jahr, monat);
            zeitraum.setWidthFull();
            zeitraum.setSelectedIndex(erfolgeZeitraum);
            zeitraum.addSelectedChangeListener(event -> {
                erfolgeZeitraum = zeitraum.getSelectedIndex();
                erfolgeTag = null;
                ladeAktivenTab();
            });
            inhalt.add(erstelleWerkzeugleiste(zeitraum));
            if (erfolgeZeitraum != 0) {
                inhalt.add(erstelleKalender(belohnungen));
            }
            List<BelohnungsAnzeige> auswahl = belohnungService.filtereAnzeigen(belohnungen,
                    erfolgeZeitraum == 0 ? null : erfolgeMonat.getYear(),
                    erfolgeZeitraum == 2 ? erfolgeMonat : null, null);
            zeigeBelohnungsUebersicht(auswahl);
            List<BelohnungsAnzeige> tagesauswahl = belohnungService.filtereAnzeigen(auswahl, null, null,
                    erfolgeZeitraum == 2 ? erfolgeTag : null);
            zeigeBelohnungsKarten(tagesauswahl);
        } catch (RuntimeException exception) {
            zeigeFehler("Erfolge konnten nicht geladen werden: " + exception.getMessage());
        }
    }

    // Erstellt die Kalendernavigation und die Monats- oder Jahresübersicht
    private Div erstelleKalender(List<BelohnungsAnzeige> belohnungen) {
        Div karte = erstelleKarte();
        Button zurueck = new Button("‹", event -> verschiebeKalender(-1));
        Button weiter = new Button("›", event -> verschiebeKalender(1));
        zurueck.getElement().setAttribute("aria-label", "Vorheriger Zeitraum");
        weiter.getElement().setAttribute("aria-label", "Nächster Zeitraum");
        String titel = erfolgeZeitraum == 1 ? String.valueOf(erfolgeMonat.getYear())
                : erfolgeMonat.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.GERMAN));
        HorizontalLayout navigation = new HorizontalLayout(zurueck, new H3(titel), weiter);
        navigation.setAlignItems(Alignment.CENTER);
        navigation.getStyle().set("flex-wrap", "wrap");
        karte.add(navigation);
        Div raster = new Div();
        raster.getStyle().set("display", "grid").set("gap", "6px")
                .set("grid-template-columns", erfolgeZeitraum == 1
                        ? "repeat(auto-fit, minmax(min(110px, 100%), 1fr))" : "repeat(7, minmax(0, 1fr))");
        if (erfolgeZeitraum == 1) {
            for (int i = 1; i <= 12; i++) {
                YearMonth monat = YearMonth.of(erfolgeMonat.getYear(), i);
                List<BelohnungsAnzeige> monatsbelohnungen = belohnungService.filtereAnzeigen(belohnungen, null, monat, null);
                long punkte = belohnungService.summiereAnzeigen(monatsbelohnungen);
                Button feld = new Button(monat.format(DateTimeFormatter.ofPattern("MMM", Locale.GERMAN))
                        + " · " + punkte, event -> {
                    erfolgeMonat = monat;
                    erfolgeZeitraum = 2;
                    erfolgeTag = null;
                    ladeAktivenTab();
                });
                feld.setWidthFull();
                feld.getStyle().set("min-width", "0");
                raster.add(erstelleKalenderfeld(feld, monatsbelohnungen));
            }
        } else {
            for (String tag : List.of("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So")) {
                Span kopf = new Span(tag);
                kopf.getStyle().set("text-align", "center");
                raster.add(kopf);
            }
            for (int i = 1; i < erfolgeMonat.atDay(1).getDayOfWeek().getValue(); i++) {
                raster.add(new Div());
            }
            for (int i = 1; i <= erfolgeMonat.lengthOfMonth(); i++) {
                LocalDate datum = erfolgeMonat.atDay(i);
                List<BelohnungsAnzeige> tagesbelohnungen = belohnungService.filtereAnzeigen(belohnungen, null, null, datum);
                boolean hatBelohnung = !tagesbelohnungen.isEmpty();
                Button feld = new Button(String.valueOf(i), event -> {
                    erfolgeTag = datum.equals(erfolgeTag) ? null : datum;
                    ladeAktivenTab();
                });
                feld.setWidthFull();
                feld.getStyle().set("min-width", "0").set("padding", "0");
                if (hatBelohnung) feld.getStyle().set("color", "#27864B");
                if (datum.equals(erfolgeTag)) feld.getStyle().set("border", "2px solid var(--readly-primaer)");
                feld.getElement().setAttribute("aria-pressed", String.valueOf(datum.equals(erfolgeTag)));
                raster.add(erstelleKalenderfeld(feld, tagesbelohnungen));
            }
        }
        // Die sieben Wochentage bleiben auch bei schmalen Fenstern zusammen.
        Div kalenderContainer = new Div(raster);
        kalenderContainer.getStyle().set("width", "100%").set("overflow-x", "auto");
        if (erfolgeZeitraum == 2) raster.getStyle().set("min-width", "420px");
        karte.add(kalenderContainer);
        if (erfolgeTag != null && erfolgeZeitraum == 2) {
            karte.add(new Button("Ganzen Monat anzeigen", event -> {
                erfolgeTag = null;
                ladeAktivenTab();
            }));
        }
        return karte;
    }

    // Wechselt zum vorherigen oder nächsten Kalenderzeitraum.
    private void verschiebeKalender(int richtung) {
        erfolgeMonat = erfolgeZeitraum == 1 ? erfolgeMonat.plusYears(richtung)
                : erfolgeMonat.plusMonths(richtung);
        erfolgeTag = null;
        ladeAktivenTab();
    }


    // Zeigt die Punkte und Abzeichen des gewählten Zeitraums an.
    private void zeigeBelohnungsUebersicht(List<BelohnungsAnzeige> belohnungen) {
        Div karte = erstelleKarte();
        String zeitraum = erfolgeZeitraum == 0 ? "Gesamt" : erfolgeZeitraum == 1
                ? String.valueOf(erfolgeMonat.getYear())
                : erfolgeMonat.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.GERMAN));
        karte.add(new H3("Meine Erfolge – " + zeitraum),
                new Paragraph("Gesammelte Punkte: " + belohnungService.summiereAnzeigen(belohnungen)),
                new Paragraph("Erhaltene Abzeichen: " + belohnungService.zaehleAnzeigen(belohnungen)));
        inhalt.add(karte);
    }

    // Zeigt alle vergebenen Belohnungen einschließlich reiner Punktebelohnungen an.
    private void zeigeBelohnungsKarten(List<BelohnungsAnzeige> belohnungen) {
        Div karte = erstelleKarte();
        karte.add(new H3("Erhaltene Belohnungen" + (erfolgeZeitraum == 2 && erfolgeTag != null
                ? " – " + erfolgeTag.format(DATUM_FORMAT) : "")));
        Div raster = new Div();
        raster.getStyle().set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fill, minmax(min(180px, 100%), 1fr))")
                .set("gap", "16px");
        for (BelohnungsAnzeige belohnung : belohnungen) {
            Div feld = erstelleAbzeichenKarte((belohnung.name() != null && !belohnung.name().isBlank())
                    ? belohnung.name() : "Punktebelohnung", belohnung.leseserie());
            feld.add(new Span(belohnung.leseserie() ? "Leseserie" : "Challenge"));
            feld.add(new Span("+" + belohnungService.summiereAnzeigen(List.of(belohnung)) + " Punkte"),
                    new Span(belohnung.datum().format(DATUM_FORMAT)));
            raster.add(feld);
        }
        if (belohnungen.isEmpty()) karte.add(new Paragraph("Keine Belohnungen in diesem Zeitraum."));
        else karte.add(raster);
        inhalt.add(karte);
    }

    // Zeigt erhaltene und noch gesperrte Leseserie-Abzeichen.
    private void zeigeLeseserieAbzeichen(List<BelohnungsAnzeige> alle) {
        Div karte = erstelleKarte();
        karte.add(new H3("Leseserie-Abzeichen"), new Paragraph(alle.stream().filter(BelohnungsAnzeige::leseserie).count() + " von 24 freigeschaltet"));
        Div raster = new Div();
        raster.getStyle().set("display", "grid").set("grid-template-columns", "repeat(auto-fill, minmax(min(180px, 100%), 1fr))").set("gap", "16px");
        for (var stufe : belohnungService.findeStufen()) {
            var erhalten = alle.stream().filter(b -> b.leseserie() && b.tage() == stufe.tage()).findFirst();
            Div feld = new Div(new Span(erhalten.isPresent() ? stufe.symbol() : "🔒"), new H3(stufe.name()),
                    new Span(stufe.tage() + " Tage · +" + stufe.punkte() + " Punkte"),
                    new Paragraph(erhalten.map(b -> "Freigeschaltet am " + b.datum().format(DATUM_FORMAT)).orElse("Gesperrt")));
            feld.getStyle().set("border", "1px solid var(--readly-rahmen)").set("border-radius", "12px").set("padding", "12px").set("text-align", "center");
            raster.add(feld);
        }
        if (raster.getChildren().findAny().isEmpty()) karte.add(new Paragraph("Keine Leseserie-Belohnungen in diesem Zeitraum."));
        karte.add(raster);
        inhalt.add(karte);
    }

    // Erstellt eine Karte für ein erhaltenes Abzeichen.
    private Div erstelleAbzeichenKarte(String name, boolean leseserie) {
        Div karte = new Div();
        karte.getStyle()
                .set("background", "var(--readly-hintergrund)")
                .set("border", "1px solid var(--readly-rahmen)")
                .set("border-radius", "12px")
                .set("padding", "20px 12px")
                .set("display", "flex")
                .set("flex-direction", "column")
                .set("align-items", "center")
                .set("justify-content", "center")
                .set("text-align", "center")
                .set("gap", "10px");

        Component symbol = new Span(abzeichenSymbol(name));
        symbol.getStyle().set("font-size", "2.5rem");
        symbol.getElement().setAttribute("aria-hidden", "true");

        Span bezeichnung = new Span(name);
        bezeichnung.getStyle()
                .set("font-weight", "600")
                .set("color", "var(--readly-text)");

        Span status = new Span("Freigeschaltet");
        status.getStyle()
                .set("font-size", "0.85rem")
                .set("color", "var(--readly-text-sekundaer)");

        karte.add(symbol, bezeichnung, status);
        return karte;
    }

    // Symbole hinzufügen
    private String abzeichenSymbol(String name) {
        for (var stufe : belohnungService.findeStufen()) {
            if (stufe.name().equals(name)) return stufe.symbol();
        }
        return switch (name) {
            case "Lesekönig" -> "👑";
            case "Monatsheld" -> "💎";
            case "Leseroutine" -> "📚";
            default -> "🏅";
        };
    }

    // Liefert die lesbare Bezeichnung des Challenge-Typs.
    private String typBezeichnung(ChallengeTyp typ) {
        if (typ == null) {
            return "Lesechallenge";
        }
        return switch (typ) {
            case JAHRESCHALLENGE -> "Jahreschallenge";
            case MONATSCHALLENGE -> "Monatschallenge";
            case TAEGLICHE_CHALLENGE -> "Tägliche Challenge";
        };
    }

    private Div erstelleKarte() {
        Div karte = new Div();
        karte.setWidthFull();
        karte.getStyle()
                .set("background", "var(--readly-flaeche)")
                .set("border", "1px solid var(--readly-rahmen)")
                .set("border-radius", "16px")
                .set("padding", "24px")
                .set("box-sizing", "border-box")
                .set("min-width", "0")
                .set("overflow-wrap", "anywhere");
        return karte;
    }
    // Zeigt eine grüne Erfolgsmeldung an.
    private void zeigeErfolg(String nachricht) {
        Notification.show(nachricht).addThemeVariants(com.vaadin.flow.component.notification.NotificationVariant.LUMO_SUCCESS);
    }

    // Zeigt eine rote Fehlermeldung an.
    private void zeigeFehler(String nachricht) {
        Notification.show(nachricht == null ? "Ein Fehler ist aufgetreten." : nachricht).addThemeVariants(com.vaadin.flow.component.notification.NotificationVariant.LUMO_ERROR);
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
}