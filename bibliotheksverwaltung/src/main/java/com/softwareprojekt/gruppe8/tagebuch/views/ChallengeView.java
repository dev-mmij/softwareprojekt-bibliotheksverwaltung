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
import com.softwareprojekt.gruppe8.tagebuch.service.FreundeChallengeService;
import com.softwareprojekt.gruppe8.tagebuch.service.ChallengeHinweisService;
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
import com.vaadin.flow.router.RouterLink;
import com.vaadin.flow.router.QueryParameters;
import jakarta.annotation.security.PermitAll;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.Locale;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Route(value = "challenges", layout = MainLayout.class)
@Menu(title = "Lesechallenges", order = 220)
@PermitAll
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

    // Platziert die Aktualisierung rechts neben der Navigation.
    static HorizontalLayout erstelleWerkzeugleiste(Tabs navigation, Runnable neuLaden) {
        Button aktualisieren = new Button("Aktualisieren", event -> neuLaden.run());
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
        inhalt.add(erstelleWerkzeugleiste(navigation, this::ladeAktivenTab));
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
                if (challengeService.pruefeAbschluesse(benutzer.getId()) > 0) zeigeErfolg("Challenge abgeschlossen! Belohnung erhalten.");
                letzteAbschlusspruefung = heute;
            } catch (RuntimeException e) { zeigeFehler(e.getMessage()); }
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
        inhalt.add(erstelleWerkzeugleiste(untertabs, this::ladeAktivenTab), liste);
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
                    zeigeFehler("Lesestatus konnte nicht gespeichert werden.");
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
            zeigeFehler("Challenges konnten nicht geladen werden: " + exception.getMessage());
        }
    }


    // Einzelne challenge anzeigen
    private Div erstelleChallengeKarte(User benutzer,
                                       Lesechallenge challenge,
                                       TeilnahmeStatus status,
                                       ChallengeService.ChallengeFortschritt fortschrittDaten,
                                       BelohnungsAnzeige erhalten) {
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
                // Zeigt nur den heutigen Lesefortschritt; die Prüfung aller Tage bleibt im Service.
                int ziel = statistik.zielSeitenProTag();
                int gelesen = statistik.seitenProTag().getOrDefault(jetzt.toLocalDate(), 0);
                int prozent = challengeService.berechneFortschritt(gelesen, ziel);
                boolean tageszielErreicht = ziel > 0 && gelesen >= ziel;
                zeigeFortschrittsbalken(karte, "Heute: " + gelesen + " / " + ziel
                        + " Seiten gelesen (" + prozent + " %)", prozent, tageszielErreicht);
                if (tageszielErreicht) {
                    Span erfolg = new Span("✓ Tagesziel erreicht");
                    erfolg.getStyle().set("display", "block")
                            .set("color", "var(--lumo-success-text-color)")
                            .set("font-weight", "600").set("margin-top", "8px");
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
        stand.getStyle().set("display", "block").set("margin-top", "12px");

        Div hintergrund = new Div();
        hintergrund.setWidthFull();
        hintergrund.setHeight("10px");
        hintergrund.getStyle()
                .set("background", "var(--readly-rahmen)")
                .set("border-radius", "8px")
                .set("overflow", "hidden");
        hintergrund.getElement().setAttribute("role", "progressbar");
        hintergrund.getElement().setAttribute("aria-label", text);
        hintergrund.getElement().setAttribute("aria-valuemin", "0");
        hintergrund.getElement().setAttribute("aria-valuemax", "100");
        hintergrund.getElement().setAttribute("aria-valuenow", Integer.toString(prozent));

        Div fortschritt = new Div();
        fortschritt.setWidth(prozent + "%");
        fortschritt.setHeight("100%");
        fortschritt.getStyle().set("background", zielErreicht
                ? "var(--lumo-success-color)" : "var(--readly-primaer)");
        hintergrund.add(fortschritt);
        karte.add(stand, hintergrund);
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

    // Erstellt eine gemeinsame Karte im Readly-Design.
    static Div erstelleKarte() {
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
    static void zeigeFehler(String nachricht) {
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