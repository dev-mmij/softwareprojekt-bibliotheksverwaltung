//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.views;

import com.softwareprojekt.gruppe8.common.views.ReadlySeitennavigation;
import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.softwareprojekt.gruppe8.tagebuch.service.BelohnungService.BelohnungsAnzeige;
import com.softwareprojekt.gruppe8.tagebuch.domain.ChallengeTeilnahme;
import com.softwareprojekt.gruppe8.tagebuch.domain.ChallengeTyp;
import com.softwareprojekt.gruppe8.tagebuch.domain.Lesechallenge;
import com.softwareprojekt.gruppe8.tagebuch.service.BelohnungService;
import com.softwareprojekt.gruppe8.tagebuch.service.ChallengeService;
import com.softwareprojekt.gruppe8.tagebuch.service.FreundeChallengeService;
import com.softwareprojekt.gruppe8.tagebuch.service.ChallengeHinweisService;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.softwareprojekt.gruppe8.tagebuch.domain.TeilnahmeStatus;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import com.vaadin.flow.router.QueryParameters;
import jakarta.annotation.security.PermitAll;
import org.vaadin.lineawesome.LineAwesomeIconUrl;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.Locale;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Route(value = "challenges", layout = MainLayout.class)
@Menu(title = "Lesechallenges", order = 220, icon = LineAwesomeIconUrl.TROPHY_SOLID)
@PermitAll
@StyleSheet("context://styles/tagebuch/tagebuch-common.css")
@StyleSheet("context://styles/tagebuch/abzeichen.css")
@StyleSheet("context://styles/tagebuch/challenge.css")
@StyleSheet("context://styles/tagebuch/meineerfolge.css")
@StyleSheet("context://styles/tagebuch/freunde-challenge.css")
public class ChallengeView extends VerticalLayout implements com.vaadin.flow.router.BeforeEnterObserver {

    private static final DateTimeFormatter DATUM_FORMAT =
            DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final ChallengeService challengeService;
    private final BelohnungService belohnungService;
    private final AuthenticatedUser authenticatedUser;
    private final MeineErfolgeView meineErfolgeView;
    private final FreundeChallengeView freundeChallengeView;
    private final ChallengeHinweisService hinweisService;
    private final VerticalLayout inhalt = new VerticalLayout();
    private final Tab challengesTab = new Tab("Challenges");
    private final Tab freundeTab = new Tab("Freunde-Challenges");
    private final Tab erfolgeTab = new Tab("Meine Erfolge");

    private final Tab abzeichenTab = new Tab("Abzeichen");
    private final Tabs tabs = new Tabs(challengesTab, freundeTab, erfolgeTab, abzeichenTab);

    private boolean seitenAbzeichenAnzeigen = false;
    private boolean abgeschlosseneAnzeigen = false;
    private static final int CHALLENGES_PRO_SEITE = 4;
    private int challengeSeite;
    private boolean navigationLaeuft;
    private Long angezeigterBenutzerId;
    private LocalDate letzteAbschlusspruefung;

    // Initialisiert ChallengeView.
    public ChallengeView(ChallengeService challengeService,
                         BelohnungService belohnungService,
                         AuthenticatedUser authenticatedUser,
                         FreundeChallengeService freundeChallengeService,
                         ChallengeHinweisService hinweisService) {
        this.challengeService = challengeService;
        this.belohnungService = belohnungService;
        this.authenticatedUser = authenticatedUser;
        this.meineErfolgeView = new MeineErfolgeView(belohnungService, this::ladeAktivenTab);
        this.hinweisService = hinweisService;
        this.freundeChallengeView = new FreundeChallengeView(freundeChallengeService, hinweisService, () -> ladeAktivenTab(false));

        VerticalLayout seitenContainer = ReadlyUi.erstelleSeitenContainer(this, "challenge");

        H1 titel = new H1("Lesechallenges");
        titel.addClassName("challenge-titel");

        Paragraph beschreibung = new Paragraph(
                "Nimm an Lesechallenges teil und entdecke deine Erfolge.");
        beschreibung.addClassName("challenge-beschreibung");

        tabs.setWidthFull();
        tabs.addSelectedChangeListener(event -> {
            if (!navigationLaeuft) {
                meineErfolgeView.setzeNavigationZurueck();
                challengeSeite = 0;
                ladeAktivenTab();
            }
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
        kopf.addClassName("challenge-kopf");
        addComponentAtIndex(0, kopf);
        seitenContainer.add(tabs, inhalt);
    }

    // Öffnet den gewünschten Haupttab bei direkter Navigation.
    @Override
    public void beforeEnter(com.vaadin.flow.router.BeforeEnterEvent event) {
        String tab = event.getLocation().getQueryParameters().getParameters()
                .getOrDefault("tab", List.of("challenges")).stream().findFirst().orElse("challenges");
        var parameter = event.getLocation().getQueryParameters().getParameters();
        meineErfolgeView.setzeNavigationZurueck();
        challengeSeite = 0;
        if ("erfolge".equals(tab)) {
            String schluessel = parameter.getOrDefault("erfolg", List.of("")).stream().findFirst().orElse("");
            if (schluessel.matches("(?:challenge|serie)-[0-9]+")) {
                meineErfolgeView.fokussiereBelohnung(schluessel);
            }
        } else if ("abgeschlossen".equals(tab)) {
            abgeschlosseneAnzeigen = true;
        }
        navigationLaeuft = true;
        try {
            tabs.setSelectedTab(switch (tab) {
                case "freunde" -> freundeTab;
                case "erfolge" -> erfolgeTab;
                case "abzeichen" -> abzeichenTab;
                default -> challengesTab;
            });
        } finally {
            navigationLaeuft = false;
        }
        ladeAktivenTab();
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
        inhalt.add(ReadlyUi.erstelleWerkzeugleiste(navigation, this::ladeAktivenTab));
        try {
            if (pruefen) belohnungService.pruefeLeseserie(benutzer.getId());
            if (seitenAbzeichenAnzeigen) {
                zeigeSeitenAbzeichen(belohnungService.berechneSeitenAbzeichen(benutzer.getId()));
            } else {
                zeigeLeseserieAbzeichen(belohnungService.berechneLeseserieAbzeichen(benutzer.getId()));
            }
        } catch (RuntimeException exception) {
            ReadlyUi.zeigeFehler("Abzeichen konnten nicht geladen werden: " + exception.getMessage());
        }
    }

    // Aktiven Tab
    private void ladeAktivenTab() {
        ladeAktivenTab(true);
    }

    // Lädt die Ansicht ohne erneute Abschlussprüfung, sofern der Benutzer unverändert ist.
    private void ladeAktivenTab(boolean pruefen) {
        inhalt.removeAll();
        meineErfolgeView.removeAll();
        freundeChallengeView.leeren();
        User benutzer = authenticatedUser.get().orElse(null);
        if (benutzer == null) {
            angezeigterBenutzerId = null;
            letzteAbschlusspruefung = null;
            inhalt.add(new Paragraph("Bitte melde dich an."));
            aktualisiereHinweise();
            return;
        }


        boolean benutzerGewechselt = !Objects.equals(angezeigterBenutzerId, benutzer.getId());
        angezeigterBenutzerId = benutzer.getId();
        LocalDate heute = LocalDate.now();
        boolean abschluessePruefen = pruefen || benutzerGewechselt || !heute.equals(letzteAbschlusspruefung);
        if (benutzerGewechselt) {
            letzteAbschlusspruefung = null;
            challengeSeite = 0;
            meineErfolgeView.setzeBenutzerZurueck();
            freundeChallengeView.zuruecksetzen();
        }
        if (abschluessePruefen) {
            try {
                if (challengeService.pruefeAbschluesse(benutzer.getId()) > 0) ReadlyUi.zeigeErfolg("Challenge abgeschlossen! Belohnung erhalten.");
                letzteAbschlusspruefung = heute;
            } catch (RuntimeException e) { ReadlyUi.zeigeFehler(e.getMessage()); }
        }
        if (erfolgeTab.isSelected()) {
            inhalt.add(meineErfolgeView);
            meineErfolgeView.ladeErfolge(benutzer, abschluessePruefen);
        } else if (freundeTab.isSelected()) {
            inhalt.add(freundeChallengeView);
            freundeChallengeView.laden(benutzer.getId());
        } else if (abzeichenTab.isSelected()) {
            ladeAbzeichen(benutzer, abschluessePruefen);
        } else {
            ladeChallenges(benutzer);
        }
        aktualisiereHinweise();
    }

    // Zeigt die verbleibenden ungesehenen Challenges nach dem Laden der sichtbaren Liste.
    private void aktualisiereHinweise() {
        try {
            var anzahl = hinweisService.zaehle();
            challengesTab.setLabel("Challenges" + (anzahl.offiziell() > 0 ? " (" + anzahl.offiziell() + ")" : ""));
            freundeTab.setLabel("Freunde-Challenges" + (anzahl.freunde() > 0 ? " (" + anzahl.freunde() + ")" : ""));
            freundeChallengeView.zeigeEinladungsHinweis(anzahl.freunde());
            ChallengeMenueBadge.meldeAenderung(anzahl);
        } catch (RuntimeException e) {
            challengesTab.setLabel("Challenges");
            freundeTab.setLabel("Freunde-Challenges");
            freundeChallengeView.zeigeEinladungsHinweis(0);
            org.slf4j.LoggerFactory.getLogger(ChallengeView.class).warn("Challenge-Hinweise konnten nicht geladen werden", e);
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
            challengeSeite = 0;
            ladeAktivenTab();
        });
        inhalt.add(ReadlyUi.erstelleWerkzeugleiste(untertabs, this::ladeAktivenTab), liste);
        ladeChallengeListe(benutzer, liste);
    }

    // Lädt verfügbare Challenges und die persönliche Teilnahmehistorie.
    private void ladeChallengeListe(User benutzer, VerticalLayout liste) {
        liste.removeAll();
        try {
            var anzeigen = challengeService.findeChallengeAnzeigen(benutzer.getId(), abgeschlosseneAnzeigen);
            int seiten = Math.max(1, (anzeigen.size() + CHALLENGES_PRO_SEITE - 1) / CHALLENGES_PRO_SEITE);
            challengeSeite = Math.max(0, Math.min(challengeSeite, seiten - 1));
            var sichtbare = anzeigen.subList(challengeSeite * CHALLENGES_PRO_SEITE,
                    Math.min(anzeigen.size(), (challengeSeite + 1) * CHALLENGES_PRO_SEITE));
            LocalDate heute = LocalDate.now();
            List<Lesechallenge> aktive = sichtbare.stream()
                    .filter(c -> c.status() == TeilnahmeStatus.AKTIV && challengeService.istVerfuegbar(c.challenge(), heute))
                    .filter(c -> !c.challenge().getStartdatum().isAfter(heute))
                    .map(ChallengeService.ChallengeAnzeige::challenge).toList();
            Map<Long, ChallengeService.ChallengeFortschritt> fortschritte;
            try {
                fortschritte = aktive.isEmpty() ? Map.of() : challengeService.berechneFortschritte(benutzer.getId(), aktive);
            } catch (RuntimeException exception) {
                fortschritte = Map.of();
            }
            Map<String, BelohnungsAnzeige> erhalten = abgeschlosseneAnzeigen
                    ? belohnungService.findeChallengeAnzeigen(benutzer.getId(), sichtbare.stream()
                            .filter(c -> c.status() == TeilnahmeStatus.ABGESCHLOSSEN)
                            .map(c -> c.challenge().getId()).toList()).stream()
                    .collect(java.util.stream.Collectors.toMap(BelohnungsAnzeige::schluessel, b -> b, (a, b) -> a))
                    : Map.of();
            for (var c : sichtbare) {
                liste.add(erstelleChallengeKarte(benutzer, c.challenge(), c.status(), fortschritte.get(c.challenge().getId()),
                        erhalten.get("challenge-" + c.challenge().getId())));
            }
            // Nur die erfolgreich aufgebauten aktiven Karten gelten als gesehen.
            if (!abgeschlosseneAnzeigen && !sichtbare.isEmpty()) {
                try {
                    hinweisService.offiziellGesehen(benutzer.getId(), sichtbare.stream()
                            .map(c -> c.challenge().getId()).toList());
                } catch (RuntimeException e) {
                    ReadlyUi.zeigeFehler("Lesestatus konnte nicht gespeichert werden.");
                }
            }
            if (!anzeigen.isEmpty()) {
                liste.add(ReadlySeitennavigation.erstelle(challengeSeite, seiten, zielseite -> {
                    challengeSeite = zielseite;
                    ladeAktivenTab(false);
                }));
            }
            if (liste.getComponentCount() == 0) {
                liste.add(new Paragraph(abgeschlosseneAnzeigen
                        ? "Du hast noch keine abgeschlossenen Challenges."
                        : "Derzeit sind keine Lesechallenges verfügbar."));
            }
        } catch (RuntimeException exception) {
            ReadlyUi.zeigeFehler("Challenges konnten nicht geladen werden: " + exception.getMessage());
        }
    }


    // Einzelne challenge anzeigen
    private Div erstelleChallengeKarte(User benutzer,
                                       Lesechallenge challenge,
                                       TeilnahmeStatus status,
                                       ChallengeService.ChallengeFortschritt fortschrittDaten,
                                       BelohnungsAnzeige erhalten) {
        Div karte = ReadlyUi.erstelleKarte("challenge-karte", true);

        H3 titel = new H3(challenge.getTitel());
        titel.addClassName("challenge-kartentitel");
        karte.add(titel);

        Span typ = new Span(typBezeichnung(challenge.getTyp()));
        typ.addClassName("challenge-typ");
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
                    AbzeichenDarstellung.symbol(abzeichenSymbol(challenge.getAbzeichenName())),
                    new Span("Abzeichen: " + challenge.getAbzeichenName()));
            abzeichen.addClassName("challenge-auszeichnung");
            abzeichen.setAlignItems(Alignment.CENTER);
            karte.add(abzeichen);
        }

        if (status == TeilnahmeStatus.ABGESCHLOSSEN) {
            Span erfolg = new Span("Erfolgreich abgeschlossen – Belohnung erhalten");
            erfolg.addClassName("challenge-abschluss");
            karte.add(erfolg);
            if (erhalten != null) {
                karte.add(new Paragraph("Belohnung erhalten am " + erhalten.datum().format(DATUM_FORMAT)
                        + " · +" + erhalten.punkte() + " Punkte"));
                RouterLink link = new RouterLink("Erfolg ansehen", ChallengeView.class);
                link.setQueryParameters(QueryParameters.simple(Map.of("tab", "erfolge", "erfolg", erhalten.schluessel())));
                karte.add(new Div(link));
            }
        } else if (!challengeService.istVerfuegbar(challenge, LocalDate.now())) {
            boolean abgelaufen = challenge.getEnddatum() != null
                    && challenge.getEnddatum().isBefore(LocalDate.now());
            String text = status == TeilnahmeStatus.ABGEBROCHEN
                    ? "Teilnahme beendet – keine Belohnung"
                    : abgelaufen ? "Nicht erfolgreich abgeschlossen – Ziel nicht erreicht"
                    : "Challenge derzeit nicht verfügbar – keine Belohnung";
            Span hinweis = new Span(text);
            hinweis.addClassName(abgelaufen || status == TeilnahmeStatus.ABGEBROCHEN
                    ? "challenge-hinweis-fehler" : "challenge-hinweis");
            karte.add(hinweis);
        } else if (status == TeilnahmeStatus.ABGEBROCHEN) {
            karte.add(new Span("Teilnahme beendet"));
            karte.add(new HorizontalLayout(erstelleTeilnahmeButton(benutzer, challenge, true)));
        } else if (status == TeilnahmeStatus.AKTIV) {
            Span teilnahme = new Span("Du nimmst bereits teil");
            teilnahme.addClassName("challenge-teilnahme");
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
                        ReadlyUi.zeigeErfolg("Teilnahme erfolgreich beendet.");
                        ladeAktivenTab();
                    } catch (RuntimeException ex) { ReadlyUi.zeigeFehler(ex.getMessage()); }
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
        button.addClassName("challenge-button");
        button.addClickListener(event -> {
            try {
                ChallengeTeilnahme teilnahme = challengeService.treteChallengeBei(
                        pruefeAktuellenBenutzer(benutzer), challenge.getId());
                ReadlyUi.zeigeErfolg(teilnahme.getStatus() == TeilnahmeStatus.ABGESCHLOSSEN
                        ? "Challenge abgeschlossen! Belohnung erhalten."
                        : erneut ? "Du nimmst wieder an der Challenge teil!"
                        : "Du nimmst jetzt an der Challenge teil!");
                ladeAktivenTab();
            } catch (RuntimeException exception) {
                ReadlyUi.zeigeFehler("Teilnahme fehlgeschlagen: " + exception.getMessage());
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
                // Zeigt nur den heutigen Lesefortschritt; die Prüfung aller Tage bleibt im Service.
                int ziel = statistik.zielSeitenProTag();
                int gelesen = statistik.seitenProTag().getOrDefault(jetzt.toLocalDate(), 0);
                int prozent = challengeService.berechneFortschritt(gelesen, ziel);
                boolean tageszielErreicht = ziel > 0 && gelesen >= ziel;
                zeigeFortschrittsbalken(karte, "Heute: " + gelesen + " / " + ziel
                        + " Seiten gelesen (" + prozent + " %)", prozent, tageszielErreicht);
                if (tageszielErreicht) {
                    Span erfolg = new Span("✓ Tagesziel erreicht");
                    erfolg.addClassName("challenge-tagesziel-erreicht");
                    karte.add(erfolg);
                }
                return;
            }

            var statistik = fortschrittDaten == null
                    ? challengeService.berechneStatistik(benutzer, challenge)
                    : fortschrittDaten.buchstatistik();
            int ziel = challenge.getZielWert();
            int gelesen = statistik.geleseneBuecher() == null
                    ? 0 : statistik.geleseneBuecher();
            int prozent = challengeService.berechneFortschritt(gelesen, ziel);
            zeigeFortschrittsbalken(karte, "Fortschritt: " + gelesen + " / " + ziel
                    + " Bücher (" + prozent + " %)", prozent, ziel > 0 && gelesen >= ziel);
        } catch (RuntimeException exception) {
            karte.add(new Paragraph("Fortschritt momentan nicht verfügbar."));
        }
    }

    // Zeigt den Lesefortschritt mit Prozentangabe und einem gemeinsamen Fortschrittsbalken.
    private void zeigeFortschrittsbalken(Div karte, String text, int prozent, boolean zielErreicht) {
        Span stand = new Span(text);
        stand.addClassName("challenge-stand");

        Div hintergrund = new Div();
        hintergrund.setWidthFull();
        hintergrund.addClassName("challenge-hintergrund");
        hintergrund.getElement().setAttribute("role", "progressbar");
        hintergrund.getElement().setAttribute("aria-label", text);
        hintergrund.getElement().setAttribute("aria-valuemin", "0");
        hintergrund.getElement().setAttribute("aria-valuemax", "100");
        hintergrund.getElement().setAttribute("aria-valuenow", Integer.toString(prozent));

        Div fortschritt = new Div();
        fortschritt.getElement().getStyle().set("--tagebuch-fortschritt", prozent + "%");
        fortschritt.addClassName("challenge-fortschritt");
        fortschritt.setClassName("challenge-fortschritt-erreicht", zielErreicht);
        hintergrund.add(fortschritt);
        karte.add(stand, hintergrund);
    }

    // Zeigt die verbleibende Zeit bis zum Start ohne weitere Serveranfragen an.
    private Paragraph erstelleStartCountdown(LocalDate startdatum, ZonedDateTime jetzt) {
        ZonedDateTime start = startdatum.atStartOfDay(jetzt.getZone());
        long minuten = (Duration.between(jetzt, start).toMillis() + 59_999) / 60_000;
        Paragraph countdown = new Paragraph("Challenge beginnt in " + (minuten / 1440)
                + " T. · " + (minuten % 1440 / 60) + " Std. · " + (minuten % 60) + " Min.");
        countdown.addClassName("challenge-countdown");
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

    // Zeigt erhaltene und noch gesperrte Leseserie-Abzeichen.
    private void zeigeLeseserieAbzeichen(BelohnungService.LeseserieAbzeichen abzeichen) {
        Div karte = ReadlyUi.erstelleKarte("challenge-karte", true);
        var stufen = belohnungService.findeStufen();
        var serie = abzeichen.serie();
        karte.add(new H3("Leseserie-Abzeichen"),
                new Paragraph("Aktuelle Leseserie: " + serie.aktuell() + " Tage"),
                new Paragraph(abzeichen.erhalten().size() + " von " + stufen.size() + " freigeschaltet"));
        if (serie.naechste() != null) {
            var naechste = serie.naechste();
            karte.add(erstelleAbzeichenFortschritt(naechste.name(), serie.aktuell(), naechste.tage(), "Tage"));
        } else {
            karte.add(new Paragraph("Alle Leseserie-Abzeichen freigeschaltet!"));
        }
        Div raster = new Div();
        raster.addClassName("challenge-abzeichenraster");
        for (var stufe : stufen) {
            var erhalten = abzeichen.erhalten().stream().filter(b -> b.tage() == stufe.tage()).findFirst();
            raster.add(erstelleSammlungsAbzeichen(stufe.name(), stufe.symbol(),
                    stufe.tage() + " Tage · +" + stufe.punkte() + " Punkte", erhalten.isPresent(),
                    erhalten.map(b -> "Freigeschaltet am " + b.datum().format(DATUM_FORMAT)).orElse("Gesperrt"),
                    "challenge-leseserie-abzeichen"));
        }
        karte.add(raster);
        inhalt.add(karte);
    }

    // Zeigt die aktuell erreichten Meilensteine der insgesamt gelesenen Seiten.
    private void zeigeSeitenAbzeichen(BelohnungService.SeitenAbzeichen abzeichen) {
        Div karte = ReadlyUi.erstelleKarte("challenge-karte", true);
        java.text.NumberFormat zahlen = java.text.NumberFormat.getIntegerInstance(Locale.GERMAN);
        karte.add(new H3("Seiten-Abzeichen"),
                new Paragraph(zahlen.format(abzeichen.geleseneSeiten()) + " gelesene Seiten insgesamt"),
                new Paragraph(abzeichen.anzahlFreigeschaltet() + " von " + abzeichen.stufen().size() + " freigeschaltet"));

        var naechste = abzeichen.naechsteStufe();
        if (naechste != null) {
            karte.add(erstelleAbzeichenFortschritt(naechste.name(), abzeichen.geleseneSeiten(), naechste.seiten(), "Seiten"));
        } else {
            karte.add(new Paragraph("Alle Seiten-Abzeichen freigeschaltet!"));
        }

        Div raster = new Div();
        raster.addClassName("challenge-abzeichenraster");
        for (var stufe : abzeichen.stufen()) {
            boolean erhalten = abzeichen.istFreigeschaltet(stufe);
            raster.add(erstelleSammlungsAbzeichen(stufe.name(), stufe.symbol(), zahlen.format(stufe.seiten()) + " Seiten",
                    erhalten, erhalten ? "Freigeschaltet" : "Gesperrt", "challenge-seiten-abzeichen"));
        }
        karte.add(raster);
        inhalt.add(karte);
    }

    // Erstellt eine einheitliche Abzeichenkarte für beide Sammlungen.
    private Div erstelleSammlungsAbzeichen(String name, String symbol, String ziel, boolean erhalten,
                                           String status, String klasse) {
        H3 titel = new H3(name);
        titel.addClassName("challenge-name");
        Paragraph zustand = new Paragraph(status);
        zustand.addClassName("tagebuch-abzeichen-status");
        Div feld = new Div(AbzeichenDarstellung.sammlungsSymbol(symbol, erhalten), titel, new Span(ziel), zustand);
        feld.addClassNames(klasse, "tagebuch-abzeichen-sammlungskarte");
        feld.setClassName("tagebuch-abzeichen-erhalten", erhalten);
        return feld;
    }

    // Zeigt den Fortschritt bis zur nächsten noch nicht erhaltenen Stufe.
    private Div erstelleAbzeichenFortschritt(String name, long aktuell, int ziel, String einheit) {
        java.text.NumberFormat zahlen = java.text.NumberFormat.getIntegerInstance(Locale.GERMAN);
        long stand = Math.max(0, aktuell);
        int prozent = (int) Math.floor(Math.min(1.0, (double) stand / ziel) * 100);
        long rest = Math.max(0, ziel - stand);
        Div block = new Div();
        block.addClassName("tagebuch-abzeichen-naechste");
        H3 titel = new H3("Nächstes Abzeichen: " + name);
        block.add(titel);
        zeigeFortschrittsbalken(block, zahlen.format(stand) + " / " + zahlen.format(ziel)
                + " " + einheit + " · " + prozent + " %", prozent, stand >= ziel);
        Paragraph hinweis = new Paragraph("Noch " + zahlen.format(rest) + " "
                + (rest == 1 ? ("Tage".equals(einheit) ? "Tag" : "Seite") : einheit) + " bis zum nächsten Abzeichen");
        block.add(hinweis);
        return block;
    }

    // Symbole hinzufügen
    private String abzeichenSymbol(String name) {
        return switch (name) {
            case "Lesekönig" -> "👑";
            case "Monatsheld" -> "💎";
            case "Leseroutine" -> "📚";
            case "Lesestarter" -> "🌱";
            case "Leseentdecker" -> "📖";
            case "Bücherfreund" -> "📚";
            case "Lesefieber" -> "🔥";
            case "Leseprofi" -> "🥉";
            case "Lesemeister" -> "🥈";
            case "Büchermeister" -> "🥇";
            case "Lesestar" -> "⭐";
            case "Bücherstar" -> "🌟";
            case "Lesediamant" -> "💎";
            case "Bücherwächter" -> "🛡️";
            case "Lesekrieger" -> "⚔️";
            case "Bücherchampion" -> "🏅";
            case "Lesechampion" -> "🏆";
            case "Bücherweise" -> "🦉";
            case "Leseadler" -> "🦅";
            case "Bücherkönig" -> "👑";
            case "Leseherrscher" -> "🔱";
            case "Büchendrache" -> "🐉";
            case "Lesemagier" -> "🔮";
            case "Lesephönix" -> "☀️";
            case "Bücheruniversum" -> "🌌";
            case "Lesetitan" -> "💫";
            case "Leselegende" -> "👑";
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
}
