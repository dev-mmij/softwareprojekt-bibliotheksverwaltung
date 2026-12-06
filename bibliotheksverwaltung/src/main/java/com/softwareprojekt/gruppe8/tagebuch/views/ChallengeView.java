//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.views;

import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.bibliothek.views.MeineBibliothekView;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.softwareprojekt.gruppe8.tagebuch.service.BelohnungService.BelohnungsAnzeige;
import com.softwareprojekt.gruppe8.tagebuch.domain.ChallengeTeilnahme;
import com.softwareprojekt.gruppe8.tagebuch.domain.ChallengeTyp;
import com.softwareprojekt.gruppe8.tagebuch.domain.Lesechallenge;
import com.softwareprojekt.gruppe8.tagebuch.service.BelohnungService;
import com.softwareprojekt.gruppe8.tagebuch.service.ChallengeService;
import com.softwareprojekt.gruppe8.tagebuch.service.TagebuchService;
import com.softwareprojekt.gruppe8.tagebuch.service.TagebuchService.GelesenesBuch;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Image;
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
import com.vaadin.flow.router.RouterLink;
import jakarta.annotation.security.PermitAll;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.time.YearMonth;
import java.util.Locale;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Route(value = "challenges", layout = MainLayout.class)
@Menu(title = "Lesechallenges", order = 220)
@PermitAll
public class ChallengeView extends VerticalLayout implements com.vaadin.flow.router.BeforeEnterObserver {

    private static final DateTimeFormatter DATUM_FORMAT =
            DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final ChallengeService challengeService;
    private final BelohnungService belohnungService;
    private final TagebuchService tagebuchService;
    private final AuthenticatedUser authenticatedUser;
    private final VerticalLayout inhalt = new VerticalLayout();
    private final Tab challengesTab = new Tab("Challenges");
    private final Tab erfolgeTab = new Tab("Meine Erfolge");

    private final Tab abzeichenTab = new Tab("Abzeichen");
    private final Tabs tabs = new Tabs(challengesTab, erfolgeTab, abzeichenTab);

    private boolean seitenAbzeichenAnzeigen = false;
    private boolean abgeschlosseneAnzeigen = false;
    private int erfolgeZeitraum = 0;
    private YearMonth erfolgeMonat = YearMonth.now();
    private LocalDate erfolgeTag;
    private boolean navigationLaeuft;
    private Long angezeigterBenutzerId;
    private LocalDate letzteAbschlusspruefung;

    // Initialisiert ChallengeView.
    public ChallengeView(ChallengeService challengeService,
                         BelohnungService belohnungService,
                         AuthenticatedUser authenticatedUser,
                         TagebuchService tagebuchService) {
        this.challengeService = challengeService;
        this.belohnungService = belohnungService;
        this.authenticatedUser = authenticatedUser;
        this.tagebuchService = tagebuchService;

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
        tabs.addSelectedChangeListener(event -> {
            if (!navigationLaeuft) ladeAktivenTab();
        });

        inhalt.setWidthFull();
        inhalt.setPadding(false);
        inhalt.setSpacing(true);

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

    // Öffnet den gewünschten Haupttab bei direkter Navigation.
    @Override
    public void beforeEnter(com.vaadin.flow.router.BeforeEnterEvent event) {
        String tab = event.getLocation().getQueryParameters().getParameters()
                .getOrDefault("tab", List.of("challenges")).stream().findFirst().orElse("challenges");
        navigationLaeuft = true;
        try {
            tabs.setSelectedTab(switch (tab) {
                case "erfolge" -> erfolgeTab;
                case "abzeichen" -> abzeichenTab;
                default -> challengesTab;
            });
        } finally {
            navigationLaeuft = false;
        }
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

    // Lädt die ausgewählte Sammlung der Leseserie- oder Seiten-Abzeichen.
    private void ladeAbzeichen(User benutzer, boolean pruefen) {
        Tab leseserie = new Tab("Leseserie");
        Tab seiten = new Tab("Gelesene Seiten");
        Tabs navigation = new Tabs(leseserie, seiten);
        navigation.setSelectedTab(seitenAbzeichenAnzeigen ? seiten : leseserie);
        navigation.addSelectedChangeListener(event -> {
            seitenAbzeichenAnzeigen = event.getSelectedTab() == seiten;
            ladeAktivenTab(false);
        });
        inhalt.add(erstelleWerkzeugleiste(navigation));
        try {
            if (pruefen) belohnungService.pruefeLeseserie(benutzer.getId());
            if (seitenAbzeichenAnzeigen) {
                zeigeSeitenAbzeichen(belohnungService.berechneSeitenAbzeichen(benutzer.getId()));
            } else {
                zeigeLeseserieAbzeichen(belohnungService.findeAlleAnzeigen(benutzer.getId()));
            }
        } catch (RuntimeException exception) {
            zeigeFehler("Abzeichen konnten nicht geladen werden: " + exception.getMessage());
        }
    }

    // Zeigt die erhaltenen Abzeichen und abgeschlossenen Bücher direkt im Kalenderfeld.
    private Div erstelleKalenderfeld(Button navigation, List<BelohnungsAnzeige> belohnungen,
                                     List<GelesenesBuch> buecher) {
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
        if (!buecher.isEmpty()) {
            Div coverListe = new Div();
            coverListe.getStyle().set("display", "flex").set("flex-wrap", "wrap")
                    .set("justify-content", "center").set("gap", "4px").set("margin-top", "4px");
            for (GelesenesBuch buch : buecher) {
                coverListe.add(erstelleBuchcoverLink(buch, erfolgeZeitraum == 1 ? "48px" : "40px"));
            }
            feld.add(coverListe);
        }
        return feld;
    }

    // Zeigt das Buchcover als Link zur eigenen Bibliothek.
    private RouterLink erstelleBuchcoverLink(GelesenesBuch buch, String breite) {
        String ersatzbild = "/images/cover-placeholder.png";
        String coverUrl = buch.coverUrl();
        Image cover = new Image(coverUrl == null || coverUrl.isBlank() ? ersatzbild : coverUrl,
                "Buchcover: " + buch.titel());
        cover.getStyle().set("display", "block").set("width", "100%")
                .set("aspect-ratio", "2 / 3").set("object-fit", "contain")
                .set("border-radius", "4px").set("background", "var(--readly-hintergrund)");
        cover.getElement().setAttribute("loading", "lazy");
        cover.getElement().setAttribute("onerror",
                "this.onerror=null;this.src='/images/cover-placeholder.png';");
        RouterLink link = new RouterLink("", MeineBibliothekView.class);
        link.getElement().appendChild(cover.getElement());
        String beschreibung = buch.titel() + " – gelesen am " + buch.datum().format(DATUM_FORMAT)
                + " – Meine Bibliothek öffnen";
        link.getElement().setAttribute("title", beschreibung);
        link.getElement().setAttribute("aria-label", beschreibung);
        link.getStyle().set("display", "block").set("width", breite).set("max-width", "100%")
                .set("min-width", "0").set("cursor", "pointer");
        return link;
    }

    // Aktiven Tab
    private void ladeAktivenTab() {
        ladeAktivenTab(true);
    }

    // Lädt Kalenderdaten ohne erneute Abschlussprüfung, sofern der Benutzer unverändert ist.
    private void ladeAktivenTab(boolean pruefen) {
        inhalt.removeAll();
        User benutzer = authenticatedUser.get().orElse(null);
        if (benutzer == null) {
            angezeigterBenutzerId = null;
            letzteAbschlusspruefung = null;
            inhalt.add(new Paragraph("Bitte melde dich an."));
            return;
        }


        boolean benutzerGewechselt = !Objects.equals(angezeigterBenutzerId, benutzer.getId());
        angezeigterBenutzerId = benutzer.getId();
        LocalDate heute = LocalDate.now();
        boolean abschluessePruefen = pruefen || benutzerGewechselt || !heute.equals(letzteAbschlusspruefung);
        if (benutzerGewechselt) letzteAbschlusspruefung = null;
        if (abschluessePruefen) {
            try {
                if (challengeService.pruefeAbschluesse(benutzer.getId()) > 0) zeigeErfolg("Challenge abgeschlossen! Belohnung erhalten.");
                letzteAbschlusspruefung = heute;
            } catch (RuntimeException e) { zeigeFehler(e.getMessage()); }
        }
        if (erfolgeTab.isSelected()) {
            ladeErfolge(benutzer, abschluessePruefen);
        } else if (abzeichenTab.isSelected()) {
            ladeAbzeichen(benutzer, abschluessePruefen);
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
            var anzeigen = challengeService.findeChallengeAnzeigen(benutzer.getId(), abgeschlosseneAnzeigen);
            LocalDate heute = LocalDate.now();
            List<Lesechallenge> aktive = anzeigen.stream()
                    .filter(c -> c.status() == TeilnahmeStatus.AKTIV && challengeService.istVerfuegbar(c.challenge(), heute))
                    .filter(c -> !c.challenge().getStartdatum().isAfter(heute))
                    .map(ChallengeService.ChallengeAnzeige::challenge).toList();
            Map<Long, ChallengeService.ChallengeFortschritt> fortschritte;
            try {
                fortschritte = aktive.isEmpty() ? Map.of() : challengeService.berechneFortschritte(benutzer.getId(), aktive);
            } catch (RuntimeException exception) {
                fortschritte = Map.of();
            }
            for (var c : anzeigen) {
                liste.add(erstelleChallengeKarte(benutzer, c.challenge(), c.status(), fortschritte.get(c.challenge().getId())));
            }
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
                                       TeilnahmeStatus status,
                                       ChallengeService.ChallengeFortschritt fortschrittDaten) {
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
            zeigeFortschritt(karte, benutzer, challenge, fortschrittDaten);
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
        if (!Objects.equals(aktuell.getId(), bisherigerBenutzer.getId())) {
            ladeAktivenTab();
            throw new org.springframework.security.access.AccessDeniedException("Benutzer gewechselt. Bitte wiederhole die Aktion.");
        }
        return aktuell.getId();
    }

    // Lesefortschritt
    private void zeigeFortschritt(Div karte, User benutzer, Lesechallenge challenge,
                                  ChallengeService.ChallengeFortschritt fortschrittDaten) {
        ZonedDateTime jetzt = ZonedDateTime.now();
        if (challenge.getStartdatum().isAfter(jetzt.toLocalDate())) {
            karte.add(erstelleStartCountdown(challenge.getStartdatum(), jetzt));
            return;
        }
        try {
            if (challenge.getTyp() == ChallengeTyp.TAEGLICHE_CHALLENGE) {
                var statistik = fortschrittDaten == null
                        ? challengeService.berechneTaeglicheStatistik(benutzer.getId(), challenge)
                        : fortschrittDaten.tagesstatistik();
                karte.add(new Paragraph("Tagesziel erreicht an "
                        + statistik.erfolgreicheTage() + " von "
                        + statistik.vergangeneTage() + " vergangenen Tagen."));
                return;
            }

            var statistik = fortschrittDaten == null
                    ? challengeService.berechneStatistik(benutzer, challenge)
                    : fortschrittDaten.buchstatistik();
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

    // Zeigt die verbleibende Zeit bis zum Start ohne weitere Serveranfragen an.
    private Paragraph erstelleStartCountdown(LocalDate startdatum, ZonedDateTime jetzt) {
        ZonedDateTime start = startdatum.atStartOfDay(jetzt.getZone());
        long minuten = (Duration.between(jetzt, start).toMillis() + 59_999) / 60_000;
        Paragraph countdown = new Paragraph("Challenge beginnt in " + (minuten / 1440)
                + " T. · " + (minuten % 1440 / 60) + " Std. · " + (minuten % 60) + " Min.");
        countdown.getStyle().set("color", "var(--readly-text-sekundaer)");
        countdown.getElement().executeJs("""
                const feld = this;
                const start = Number($0);
                function aktualisieren() {
                    if (!feld.isConnected) return;
                    const rest = start - Date.now();
                    if (rest <= 0) {
                        feld.textContent = 'Challenge hat begonnen. Bitte aktualisieren.';
                        return;
                    }
                    const minuten = Math.ceil(rest / 60000);
                    const tage = Math.floor(minuten / 1440);
                    const stunden = Math.floor(minuten % 1440 / 60);
                    const min = minuten % 60;
                    feld.textContent = 'Challenge beginnt in ' + tage + ' T. · '
                            + stunden + ' Std. · ' + min + ' Min.';
                    setTimeout(aktualisieren, Math.max(1, rest % 60000 || 60000));
                }
                aktualisieren();
                """, Long.toString(start.toInstant().toEpochMilli()));
        return countdown;
    }

    // Lädt die Belohnungen und zeigt die gewählte Kalenderansicht an
    private void ladeErfolge(User benutzer, boolean pruefen) {
        try {
            if (pruefen) belohnungService.pruefeLeseserie(benutzer.getId());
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
                ladeAktivenTab(false);
            });
            inhalt.add(erstelleWerkzeugleiste(zeitraum));
            if (erfolgeZeitraum != 0) {
                LocalDate start = erfolgeZeitraum == 1
                        ? LocalDate.of(erfolgeMonat.getYear(), 1, 1) : erfolgeMonat.atDay(1);
                LocalDate ende = erfolgeZeitraum == 1
                        ? LocalDate.of(erfolgeMonat.getYear(), 12, 31) : erfolgeMonat.atEndOfMonth();
                List<GelesenesBuch> buecher = tagebuchService.findeGeleseneBuecher(benutzer.getId(), start, ende);
                inhalt.add(erstelleKalender(belohnungen, buecher));
            }
            List<BelohnungsAnzeige> auswahl = belohnungService.filtereAnzeigen(belohnungen,
                    erfolgeZeitraum == 0 ? null : erfolgeMonat.getYear(),
                    erfolgeZeitraum == 2 ? erfolgeMonat : null, null);
            zeigeBelohnungsUebersicht(auswahl);
            if (erfolgeZeitraum != 2) {
                zeigeBelohnungsKarten(auswahl);
            }
        } catch (RuntimeException exception) {
            zeigeFehler("Erfolge konnten nicht geladen werden: " + exception.getMessage());
        }
    }

    // Erstellt die Kalendernavigation und die Monats- oder Jahresübersicht
    private Div erstelleKalender(List<BelohnungsAnzeige> belohnungen, List<GelesenesBuch> buecher) {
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
            Map<YearMonth, List<GelesenesBuch>> buecherProMonat = buecher.stream()
                    .collect(Collectors.groupingBy(buch -> YearMonth.from(buch.datum())));
            for (int i = 1; i <= 12; i++) {
                YearMonth monat = YearMonth.of(erfolgeMonat.getYear(), i);
                List<BelohnungsAnzeige> monatsbelohnungen = belohnungService.filtereAnzeigen(belohnungen, null, monat, null);
                long punkte = belohnungService.summiereAnzeigen(monatsbelohnungen);
                Button feld = new Button(monat.format(DateTimeFormatter.ofPattern("MMM", Locale.GERMAN))
                        + " · " + punkte, event -> {
                    erfolgeMonat = monat;
                    erfolgeZeitraum = 2;
                    erfolgeTag = null;
                    ladeAktivenTab(false);
                });
                feld.setWidthFull();
                feld.getStyle().set("min-width", "0");
                raster.add(erstelleKalenderfeld(feld, monatsbelohnungen,
                        buecherProMonat.getOrDefault(monat, List.of())));
            }
        } else {
            Map<LocalDate, List<GelesenesBuch>> buecherProTag = buecher.stream()
                    .collect(Collectors.groupingBy(GelesenesBuch::datum));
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
                List<GelesenesBuch> tagesbuecher = buecherProTag.getOrDefault(datum, List.of());
                boolean hatBelohnung = !tagesbelohnungen.isEmpty();
                Button feld = new Button(String.valueOf(i), event -> {
                    erfolgeTag = datum.equals(erfolgeTag) ? null : datum;
                    ladeAktivenTab(false);
                });
                feld.setWidthFull();
                feld.getStyle().set("min-width", "0").set("padding", "0");
                if (hatBelohnung) feld.getStyle().set("color", "#27864B");
                if (datum.equals(erfolgeTag)) feld.getStyle().set("border", "2px solid var(--readly-primaer)");
                feld.getElement().setAttribute("aria-pressed", String.valueOf(datum.equals(erfolgeTag)));
                raster.add(erstelleKalenderfeld(feld, tagesbelohnungen, tagesbuecher));
            }
        }
        // Die sieben Wochentage bleiben auch bei schmalen Fenstern zusammen.
        Div kalenderContainer = new Div(raster);
        kalenderContainer.getStyle().set("width", "100%").set("overflow-x", "auto");
        if (erfolgeZeitraum == 2) raster.getStyle().set("min-width", "420px");
        karte.add(kalenderContainer);
        if (erfolgeTag != null && erfolgeZeitraum == 2) {
            karte.add(erstelleTagesdetails(erfolgeTag,
                    buecher.stream().filter(buch -> erfolgeTag.equals(buch.datum())).toList(),
                    belohnungService.filtereAnzeigen(belohnungen, null, null, erfolgeTag)));
            karte.add(new Button("Ganzen Monat anzeigen", event -> {
                erfolgeTag = null;
                ladeAktivenTab(false);
            }));
        }
        return karte;
    }

    // Zeigt die Bücher und Belohnungen eines ausgewählten Tages kompakt im Kalender.
    private Div erstelleTagesdetails(LocalDate datum, List<GelesenesBuch> buecher,
                                     List<BelohnungsAnzeige> belohnungen) {
        Div details = new Div();
        details.getStyle().set("margin-top", "12px").set("padding", "12px")
                .set("border", "1px solid var(--readly-rahmen)").set("border-radius", "8px")
                .set("overflow-wrap", "anywhere");
        H3 titel = new H3(datum.format(DATUM_FORMAT));
        titel.getStyle().set("margin", "0 0 8px").set("font-size", "1rem");
        details.add(titel);
        if (buecher.isEmpty() && belohnungen.isEmpty()) {
            details.add(new Span("Keine abgeschlossenen Bücher oder Belohnungen an diesem Tag."));
        }
        for (GelesenesBuch buch : buecher) {
            Div buchZeile = new Div(erstelleBuchcoverLink(buch, "48px"), new Span(buch.titel()));
            buchZeile.getStyle().set("display", "flex").set("align-items", "center")
                    .set("gap", "8px").set("margin-bottom", "6px");
            details.add(buchZeile);
        }
        for (BelohnungsAnzeige belohnung : belohnungen) {
            String name = belohnung.name();
            boolean hatAbzeichen = name != null && !name.isBlank();
            String beschreibung = (hatAbzeichen ? abzeichenSymbol(name) + " " + name : "Punktebelohnung")
                    + " · +" + belohnung.punkte() + " Punkte · "
                    + (belohnung.leseserie() ? "Leseserie" : "Challenge");
            details.add(new Div(new Span(beschreibung)));
        }
        return details;
    }

    // Wechselt zum vorherigen oder nächsten Kalenderzeitraum.
    private void verschiebeKalender(int richtung) {
        erfolgeMonat = erfolgeZeitraum == 1 ? erfolgeMonat.plusYears(richtung)
                : erfolgeMonat.plusMonths(richtung);
        erfolgeTag = null;
        ladeAktivenTab(false);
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
        karte.add(new H3("Erhaltene Belohnungen"));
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

    // Zeigt die aktuell erreichten Meilensteine der insgesamt gelesenen Seiten.
    private void zeigeSeitenAbzeichen(BelohnungService.SeitenAbzeichen abzeichen) {
        Div karte = erstelleKarte();
        java.text.NumberFormat zahlen = java.text.NumberFormat.getIntegerInstance(Locale.GERMAN);
        karte.add(new H3("Seiten-Abzeichen"),
                new Paragraph(zahlen.format(abzeichen.geleseneSeiten()) + " gelesene Seiten insgesamt"),
                new Paragraph(abzeichen.anzahlFreigeschaltet() + " von " + abzeichen.stufen().size() + " freigeschaltet"));

        var naechste = abzeichen.naechsteStufe();
        if (naechste != null) {
            karte.add(new Paragraph("Nächstes Abzeichen: " + naechste.name() + " · Noch "
                    + zahlen.format(naechste.seiten() - abzeichen.geleseneSeiten()) + " Seiten"));
        } else {
            karte.add(new Paragraph("Alle Seiten-Abzeichen freigeschaltet!"));
        }

        Div raster = new Div();
        raster.getStyle().set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fill, minmax(min(180px, 100%), 1fr))")
                .set("gap", "16px");
        for (var stufe : abzeichen.stufen()) {
            boolean erhalten = abzeichen.istFreigeschaltet(stufe);
            Span symbol = new Span(erhalten ? stufe.symbol() : "🔒");
            symbol.getStyle().set("font-size", "2.5rem");
            symbol.getElement().setAttribute("aria-hidden", "true");
            H3 name = new H3(stufe.name());
            name.getStyle().set("font-size", "1rem").set("margin", "8px 0");
            Div feld = new Div(symbol, name, new Span(zahlen.format(stufe.seiten()) + " Seiten"),
                    new Paragraph(erhalten ? "Freigeschaltet" : "Gesperrt"));
            feld.getStyle().set("border", "1px solid var(--readly-rahmen)").set("border-radius", "12px")
                    .set("padding", "12px").set("text-align", "center").set("min-width", "0");
            raster.add(feld);
        }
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