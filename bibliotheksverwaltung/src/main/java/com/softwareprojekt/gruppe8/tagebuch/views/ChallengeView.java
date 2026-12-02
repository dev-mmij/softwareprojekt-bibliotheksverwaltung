//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.views;

import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.softwareprojekt.gruppe8.tagebuch.domain.ChallengeBelohnung;
import com.softwareprojekt.gruppe8.tagebuch.domain.ChallengeTeilnahme;
import com.softwareprojekt.gruppe8.tagebuch.domain.ChallengeTyp;
import com.softwareprojekt.gruppe8.tagebuch.domain.Lesechallenge;
import com.softwareprojekt.gruppe8.tagebuch.service.BelohnungService;
import com.softwareprojekt.gruppe8.tagebuch.service.ChallengeService;
import com.vaadin.flow.component.button.Button;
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
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

@Route(value = "challenges", layout = MainLayout.class)
@Menu(title = "Lesechallenges", order = 220)
@PermitAll
public class ChallengeView extends VerticalLayout {

    private static final DateTimeFormatter DATUM_FORMAT =
            DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final ChallengeService challengeService;
    private final BelohnungService belohnungService;
    private final AuthenticatedUser authenticatedUser;
    private final VerticalLayout inhalt = new VerticalLayout();
    private final Tab challengesTab = new Tab("Challenges");
    private final Tab erfolgeTab = new Tab("Meine Erfolge");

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

        setWidthFull();
        setMaxWidth("1100px");
        setPadding(true);
        setSpacing(true);
        getStyle().set("margin", "0 auto");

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

        Tabs tabs = new Tabs(challengesTab, erfolgeTab);
        tabs.setWidthFull();
        tabs.addSelectedChangeListener(event -> ladeAktivenTab());

        inhalt.setWidthFull();
        inhalt.setPadding(false);
        inhalt.setSpacing(true);

        add(titel, beschreibung, tabs, inhalt);
        ladeAktivenTab();
    }

    // Aktiven Tab
    private void ladeAktivenTab() {
        inhalt.removeAll();
        User benutzer = authenticatedUser.get().orElse(null);
        if (benutzer == null) {
            inhalt.add(new Paragraph("Bitte melde dich an."));
            return;
        }

        Button aktualisieren = new Button("Aktualisieren", event -> ladeAktivenTab());
        aktualisieren.getStyle().set("color", "var(--readly-primaer)");
        inhalt.add(aktualisieren);

        try {
            if (challengeService.pruefeAbschluesse(benutzer.getId()) > 0) zeigeErfolg("Challenge abgeschlossen! Belohnung erhalten.");
        } catch (RuntimeException e) { zeigeFehler(e.getMessage()); }
        if (erfolgeTab.isSelected()) {
            ladeErfolge(benutzer);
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
            ladeChallengeListe(benutzer, liste);
        });
        inhalt.add(untertabs, liste);
        ladeChallengeListe(benutzer, liste);
    }

    // Lädt verfügbare Challenges und die persönliche Teilnahmehistorie.
    private void ladeChallengeListe(User benutzer, VerticalLayout liste) {
        liste.removeAll();
        try {
            List<ChallengeTeilnahme> teilnahmen =
                    challengeService.findeMeineTeilnahmen(benutzer.getId());
            Map<Long, TeilnahmeStatus> statusNachId = teilnahmen.stream()
                    .collect(Collectors.toMap(t -> t.getLesechallenge().getId(),
                            ChallengeTeilnahme::getStatus));
            Map<Long, Lesechallenge> challenges = new LinkedHashMap<>();
            challengeService.findeAlleChallenges().forEach(c -> challenges.put(c.getId(), c));
            teilnahmen.forEach(t -> challenges.putIfAbsent(
                    t.getLesechallenge().getId(), t.getLesechallenge()));
            LocalDate heute = LocalDate.now();
            challenges.values().stream()
                    .filter(c -> {
                        TeilnahmeStatus status = statusNachId.get(c.getId());
                        boolean verfuegbar = istVerfuegbar(c, heute);
                        return abgeschlosseneAnzeigen
                                ? status != null && (status == TeilnahmeStatus.ABGESCHLOSSEN || !verfuegbar)
                                : verfuegbar && status != TeilnahmeStatus.ABGESCHLOSSEN;
                    })
                    .sorted(Comparator.comparing(Lesechallenge::getId).reversed())
                    .forEach(c -> liste.add(erstelleChallengeKarte(
                            benutzer, c, statusNachId.get(c.getId()))));
            if (liste.getComponentCount() == 0) {
                liste.add(new Paragraph(abgeschlosseneAnzeigen
                        ? "Du hast noch keine abgeschlossenen Challenges."
                        : "Derzeit sind keine Lesechallenges verfügbar."));
            }
        } catch (RuntimeException exception) {
            zeigeFehler("Challenges konnten nicht geladen werden: " + exception.getMessage());
        }
    }

    // Prüft, ob eine Challenge noch zur Teilnahme verfügbar ist.
    private boolean istVerfuegbar(Lesechallenge challenge, LocalDate heute) {
        return challenge.isAktiv() && !challenge.isGeloescht()
                && challenge.getEnddatum() != null
                && !challenge.getEnddatum().isBefore(heute);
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
            karte.add(new Paragraph("Abzeichen: " + challenge.getAbzeichenName()));
        }

        if (status == TeilnahmeStatus.ABGESCHLOSSEN) {
            Span erfolg = new Span("Erfolgreich abgeschlossen – Belohnung erhalten");
            erfolg.getStyle().set("color", "var(--lumo-success-text-color)");
            karte.add(erfolg);
        } else if (!istVerfuegbar(challenge, LocalDate.now())) {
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
                        challengeService.aendereTeilnahmeStatus(benutzer.getId(), challenge.getId(), TeilnahmeStatus.ABGEBROCHEN);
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
                        benutzer.getId(), challenge.getId());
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
            int prozent = ziel <= 0 ? 0 : (int) Math.min(100,
                    (100L * gelesen) / ziel);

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
            List<ChallengeBelohnung> belohnungen = belohnungService.findeBelohnungen(benutzer.getId())
                    .stream().sorted(Comparator.comparing(ChallengeBelohnung::getVergebenAm)
                            .thenComparing(ChallengeBelohnung::getId).reversed()).toList();
            Tab gesamt = new Tab("Gesamt");
            Tab jahr = new Tab("Jahr");
            Tab monat = new Tab("Monat");
            Tabs zeitraum = new Tabs(gesamt, jahr, monat);
            zeitraum.setSelectedIndex(erfolgeZeitraum);
            zeitraum.addSelectedChangeListener(event -> {
                erfolgeZeitraum = zeitraum.getSelectedIndex();
                erfolgeTag = null;
                ladeAktivenTab();
            });
            inhalt.add(zeitraum);
            if (erfolgeZeitraum != 0) {
                inhalt.add(erstelleKalender(belohnungen));
            }
            List<ChallengeBelohnung> auswahl = belohnungen.stream()
                    .filter(b -> erfolgeZeitraum == 0 || (erfolgeZeitraum == 1
                            ? b.getVergebenAm().getYear() == erfolgeMonat.getYear()
                            : YearMonth.from(b.getVergebenAm()).equals(erfolgeMonat)))
                    .toList();
            zeigeBelohnungsUebersicht(auswahl);
            zeigeBelohnungsKarten(auswahl.stream().filter(b -> erfolgeZeitraum != 2
                    || erfolgeTag == null || erfolgeTag.equals(b.getVergebenAm())).toList());
        } catch (RuntimeException exception) {
            zeigeFehler("Erfolge konnten nicht geladen werden: " + exception.getMessage());
        }
    }

    // Erstellt die Kalendernavigation und die Monats- oder Jahresübersicht
    private Div erstelleKalender(List<ChallengeBelohnung> belohnungen) {
        Div karte = erstelleKarte();
        Button zurueck = new Button("‹", event -> verschiebeKalender(-1));
        Button weiter = new Button("›", event -> verschiebeKalender(1));
        zurueck.getElement().setAttribute("aria-label", "Vorheriger Zeitraum");
        weiter.getElement().setAttribute("aria-label", "Nächster Zeitraum");
        String titel = erfolgeZeitraum == 1 ? String.valueOf(erfolgeMonat.getYear())
                : erfolgeMonat.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.GERMAN));
        HorizontalLayout navigation = new HorizontalLayout(zurueck, new H3(titel), weiter);
        navigation.setAlignItems(Alignment.CENTER);
        karte.add(navigation);
        Div raster = new Div();
        raster.getStyle().set("display", "grid").set("gap", "6px")
                .set("grid-template-columns", erfolgeZeitraum == 1
                        ? "repeat(3, minmax(0, 1fr))" : "repeat(7, minmax(0, 1fr))");
        if (erfolgeZeitraum == 1) {
            for (int i = 1; i <= 12; i++) {
                YearMonth monat = YearMonth.of(erfolgeMonat.getYear(), i);
                long punkte = summierePunkte(belohnungen.stream()
                        .filter(b -> YearMonth.from(b.getVergebenAm()).equals(monat)).toList());
                Button feld = new Button(monat.format(DateTimeFormatter.ofPattern("MMM", Locale.GERMAN))
                        + " · " + punkte, event -> {
                    erfolgeMonat = monat;
                    erfolgeZeitraum = 2;
                    erfolgeTag = null;
                    ladeAktivenTab();
                });
                feld.setWidthFull();
                raster.add(feld);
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
                boolean hatBelohnung = belohnungen.stream().anyMatch(b -> datum.equals(b.getVergebenAm()));
                Button feld = new Button(String.valueOf(i) + (hatBelohnung ? " •" : ""), event -> {
                    erfolgeTag = datum.equals(erfolgeTag) ? null : datum;
                    ladeAktivenTab();
                });
                feld.setWidthFull();
                feld.getStyle().set("min-width", "0").set("padding", "0");
                if (hatBelohnung) feld.getStyle().set("color", "#27864B");
                if (datum.equals(erfolgeTag)) feld.getStyle().set("border", "2px solid var(--readly-primaer)");
                feld.getElement().setAttribute("aria-pressed", String.valueOf(datum.equals(erfolgeTag)));
                raster.add(feld);
            }
        }
        karte.add(raster);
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

    // Summiert die tatsächlich vergebenen Punkte im ausgewählten Zeitraum
    private long summierePunkte(List<ChallengeBelohnung> belohnungen) {
        return belohnungen.stream().mapToLong(b -> b.getPunkte() == null ? 0 : b.getPunkte()).sum();
    }

    // Prüft, ob die Belohnung ein Abzeichen enthält
    private boolean hatAbzeichen(ChallengeBelohnung belohnung) {
        return belohnung.getAbzeichenName() != null && !belohnung.getAbzeichenName().isBlank();
    }

    // Zeigt die Punkte und Abzeichen des gewählten Zeitraums an.
    private void zeigeBelohnungsUebersicht(List<ChallengeBelohnung> belohnungen) {
        Div karte = erstelleKarte();
        String zeitraum = erfolgeZeitraum == 0 ? "Gesamt" : erfolgeZeitraum == 1
                ? String.valueOf(erfolgeMonat.getYear())
                : erfolgeMonat.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.GERMAN));
        karte.add(new H3("Meine Erfolge – " + zeitraum),
                new Paragraph("Gesammelte Punkte: " + summierePunkte(belohnungen)),
                new Paragraph("Erhaltene Abzeichen: " + belohnungen.stream().filter(this::hatAbzeichen).count()));
        inhalt.add(karte);
    }

    // Zeigt alle vergebenen Belohnungen einschließlich reiner Punktebelohnungen an.
    private void zeigeBelohnungsKarten(List<ChallengeBelohnung> belohnungen) {
        Div karte = erstelleKarte();
        karte.add(new H3("Meine Belohnungen" + (erfolgeZeitraum == 2 && erfolgeTag != null
                ? " – " + erfolgeTag.format(DATUM_FORMAT) : "")));
        Div raster = new Div();
        raster.getStyle().set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(min(180px, 100%), 1fr))")
                .set("gap", "16px");
        for (ChallengeBelohnung belohnung : belohnungen) {
            Div feld = erstelleAbzeichenKarte(hatAbzeichen(belohnung)
                    ? belohnung.getAbzeichenName() : "Punktebelohnung");
            feld.add(new Span("+" + summierePunkte(List.of(belohnung)) + " Punkte"),
                    new Span(belohnung.getVergebenAm().format(DATUM_FORMAT)));
            raster.add(feld);
        }
        if (belohnungen.isEmpty()) karte.add(new Paragraph("Keine Belohnungen in diesem Zeitraum."));
        else karte.add(raster);
        inhalt.add(karte);
    }

    private Div erstelleAbzeichenKarte(String name) {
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

        Span symbol = new Span(abzeichenSymbol(name));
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
        return switch (name) {
            case "Lesekönig" -> "👑";
            case "Monatsheld" -> "🌟";
            case "Leseroutine" -> "📖";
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
                .set("box-sizing", "border-box");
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
}