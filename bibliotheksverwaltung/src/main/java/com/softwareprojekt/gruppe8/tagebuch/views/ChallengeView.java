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
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;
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

    // KONSTRUKTOR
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

    // AKTIVEN TAB LADEN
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

        if (erfolgeTab.isSelected()) {
            ladeErfolge(benutzer);
        } else {
            ladeChallenges(benutzer);
        }
    }

    // VERFÜGBARE CHALLENGES LADEN
    private void ladeChallenges(User benutzer) {
        try {
            Set<Long> meineChallengeIds = challengeService
                    .findeMeineTeilnahmen(benutzer.getId()).stream()
                    .map(ChallengeTeilnahme::getLesechallenge)
                    .filter(challenge -> challenge != null && challenge.getId() != null)
                    .map(Lesechallenge::getId)
                    .collect(Collectors.toSet());

            LocalDate heute = LocalDate.now();
            List<Lesechallenge> challenges = challengeService.findeAlleChallenges().stream()
                    .filter(Lesechallenge::isAktiv)
                    .filter(challenge -> challenge.getEnddatum() != null)
                    .filter(challenge -> !challenge.getEnddatum().isBefore(heute))
                    .toList();

            if (challenges.isEmpty()) {
                inhalt.add(new Paragraph("Derzeit sind keine Lesechallenges verfügbar."));
                return;
            }

            for (Lesechallenge challenge : challenges) {
                inhalt.add(erstelleChallengeKarte(
                        benutzer, challenge, meineChallengeIds.contains(challenge.getId())));
            }
        } catch (RuntimeException exception) {
            inhalt.add(new Paragraph("Challenges konnten nicht geladen werden: "
                    + exception.getMessage()));
        }
    }

    // EINZELNE CHALLENGE ANZEIGEN
    private Div erstelleChallengeKarte(User benutzer,
                                       Lesechallenge challenge,
                                       boolean angemeldet) {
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

        if (angemeldet) {
            Span teilnahme = new Span("Du nimmst bereits teil");
            teilnahme.getStyle().set("font-weight", "600")
                    .set("color", "var(--readly-primaer)");
            karte.add(teilnahme);
            zeigeFortschritt(karte, benutzer, challenge);
        } else {
            Button teilnehmen = new Button("Teilnehmen");
            teilnehmen.getStyle()
                    .set("background", "var(--readly-primaer)")
                    .set("color", "white")
                    .set("border-radius", "8px");
            teilnehmen.addClickListener(event -> {
                try {
                    challengeService.treteChallengeBei(benutzer.getId(), challenge.getId());
                    Notification.show("Du nimmst jetzt an der Challenge teil!");
                    ladeAktivenTab();
                } catch (RuntimeException exception) {
                    Notification.show("Teilnahme fehlgeschlagen: " + exception.getMessage());
                }
            });
            karte.add(new HorizontalLayout(teilnehmen));
        }
        return karte;
    }

    // LESEFORTSCHRITT ANZEIGEN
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

    // BELOHNUNGEN UND ABZEICHEN ANZEIGEN
    private void ladeErfolge(User benutzer) {
        try {
            Long benutzerId = benutzer.getId();
            List<ChallengeBelohnung> belohnungen =
                    belohnungService.findeBelohnungen(benutzerId);

            int punkte = belohnungService.berechneGesamtpunkte(benutzerId);
            long anzahlAbzeichen = belohnungService.zaehleAbzeichen(benutzerId);

            Div uebersicht = erstelleKarte();
            H3 titel = new H3("Meine Erfolge");
            titel.getStyle()
                    .set("font-family", "var(--readly-schrift-ueberschrift)")
                    .set("margin-top", "0");
            uebersicht.add(titel,
                    new Paragraph("Gesammelte Punkte: " + punkte),
                    new Paragraph("Erhaltene Abzeichen: " + anzahlAbzeichen));
            inhalt.add(uebersicht);

            Div abzeichenKarte = erstelleKarte();
            H3 abzeichenTitel = new H3("Meine Abzeichen");
            abzeichenTitel.getStyle()
                    .set("font-family", "var(--readly-schrift-ueberschrift)")
                    .set("margin-top", "0");
            abzeichenKarte.add(abzeichenTitel);

            Div abzeichenRaster = new Div();
            abzeichenRaster.setWidthFull();
            abzeichenRaster.getStyle()
                    .set("display", "grid")
                    .set("grid-template-columns", "repeat(auto-fit, minmax(180px, 1fr))")
                    .set("gap", "16px");

            for (ChallengeBelohnung belohnung : belohnungen) {
                String name = belohnung.getAbzeichenName();
                if (name != null && !name.isBlank()) {
                    abzeichenRaster.add(erstelleAbzeichenKarte(name));
                }
            }

            if (abzeichenRaster.getComponentCount() == 0) {
                Paragraph hinweis = new Paragraph(
                        "Du hast noch keine Abzeichen erhalten.");
                hinweis.getStyle().set("color", "var(--readly-text-sekundaer)");
                abzeichenKarte.add(hinweis);
            } else {
                abzeichenKarte.add(abzeichenRaster);
            }
            inhalt.add(abzeichenKarte);

            if (belohnungen.isEmpty()) {
                Paragraph hinweis = new Paragraph(
                        "Nimm an einer Challenge teil und erreiche ihr Ziel, "
                                + "um Punkte und Abzeichen zu sammeln!");
                hinweis.getStyle().set("color", "var(--readly-text-sekundaer)");
                inhalt.add(hinweis);
            }
        } catch (RuntimeException exception) {
            inhalt.add(new Paragraph(
                    "Erfolge konnten nicht geladen werden: " + exception.getMessage()));
        }
    }

    // EIN ERHALTENES ABZEICHEN ALS KARTE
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

    // SYMBOL PASSEND ZUM ABZEICHENNAMEN
    private String abzeichenSymbol(String name) {
        return switch (name) {
            case "Lesekönig" -> "👑";
            case "Monatsheld" -> "🌟";
            case "Leseroutine" -> "📖";
            default -> "🏅";
        };
    }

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

    // READLY-KARTENSTIL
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
}