//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.views;

import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.tagebuch.domain.ChallengeTyp;
import com.softwareprojekt.gruppe8.tagebuch.domain.Lesechallenge;
import com.softwareprojekt.gruppe8.tagebuch.service.ChallengeService;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.component.ComponentEventListener;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.Route;

import jakarta.annotation.security.RolesAllowed;
import org.vaadin.lineawesome.LineAwesomeIconUrl;
import org.springframework.data.domain.Page;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.softwareprojekt.gruppe8.tagebuch.domain.ChallengeTeilnahme;

@Route(value = "admin/challenges/new", layout = MainLayout.class)
@Menu(title = "Challenge erstellen", order = 910, icon = LineAwesomeIconUrl.PLUS_CIRCLE_SOLID)
@RolesAllowed("ADMIN")
public class AdminChallengeView extends VerticalLayout {

    private final ChallengeService challengeService;

    private final Tab erstellenTab = new Tab("Neue Challenge erstellen");
    private final Tab verwaltenTab = new Tab("Challenges verwalten");
    private final Tab aktivTab = new Tab("Aktive Challenges");
    private final Tab inaktivTab = new Tab("Deaktivierte Challenges");
    private final Tab geloeschtTab = new Tab("Gelöschte Challenges");
    private final Tabs hauptTabs = new Tabs(erstellenTab, verwaltenTab);
    private final Tabs statusTabs = new Tabs(aktivTab, inaktivTab, geloeschtTab);
    private final Button speichern = new Button();
    private final Button abbrechen = new Button("Abbrechen");
    private Long bearbeitungsId;
    private int verwaltungsSeite = 0;
    private final Span verwaltungsAnzahl = new Span();
    private final ReadlySeitennavigation seitennavigation = new ReadlySeitennavigation(zielseite -> {
        verwaltungsSeite = zielseite;
        ladeAktiveChallenges();
    });


    private static final DateTimeFormatter DATUM_FORMAT =
            DateTimeFormatter.ofPattern("dd.MM.yyyy");

    // Formularfelder
    private final Select<ChallengeTyp> typ = new Select<>();

    private final TextField challengeTitel =
            new TextField("Titel");

    private final TextArea challengeBeschreibung =
            new TextArea("Beschreibung");

    private final DatePicker startdatum =
            new DatePicker("Startdatum");

    private final DatePicker enddatum =
            new DatePicker("Enddatum");

    private final IntegerField zielWert =
            new IntegerField("Zielwert");

    private final IntegerField belohnungPunkte =
            new IntegerField("Belohnungspunkte");

    private final Select<String> abzeichenName =
            new Select<>();

    // Tabelle für die Challenge-Verwaltung
    private final Grid<Lesechallenge> challengeGrid =
            new Grid<>(Lesechallenge.class, false);

    // Initialisiert AdminChallengeView.
    public AdminChallengeView(ChallengeService challengeService) {

        this.challengeService = challengeService;

        VerticalLayout seitenContainer = erstelleSeitenContainer();

        H1 titel = new H1("Challenge-Verwaltung");

        titel.getStyle()
                .set("font-family",
                        "var(--readly-schrift-ueberschrift)")
                .set("color", "var(--readly-text)")
                .set("margin-bottom", "0");

        Paragraph beschreibung = new Paragraph(
                "Erstelle neue Lesechallenges und " +
                        "verwalte bestehende Challenges."
        );

        beschreibung.getStyle()
                .set("color", "var(--readly-text-sekundaer)")
                .set("margin-top", "0");

        hauptTabs.setWidthFull();
        statusTabs.setWidthFull();
        Div formular = erstelleFormularKarte();
        Div verwaltung = erstelleVerwaltungsKarte();
        verwaltung.setVisible(false);
        hauptTabs.addSelectedChangeListener(event -> {
            boolean erstellen = event.getSelectedTab() == erstellenTab;
            formular.setVisible(erstellen);
            verwaltung.setVisible(!erstellen);
            if (!erstellen) ladeAktiveChallenges();
        });
        // Zeigt die Überschrift mit Beschreibung links am Seitenanfang.
        VerticalLayout kopf = new VerticalLayout(titel, beschreibung);
        kopf.setWidthFull();
        kopf.setPadding(true);
        kopf.setSpacing(true);
        kopf.setAlignItems(Alignment.START);
        kopf.getStyle().set("padding-bottom", "0").set("text-align", "left")
                .set("box-sizing", "border-box");
        addComponentAtIndex(0, kopf);
        seitenContainer.add(hauptTabs, formular, verwaltung);
    }

    // Konfiguriert die Datumsauswahl mit deutschen Bezeichnungen und Montag als Wochenbeginn.
    private void konfiguriereDatePicker(DatePicker datePicker) {
        datePicker.setLocale(Locale.GERMANY);
        datePicker.setI18n(new DatePicker.DatePickerI18n()
                .setFirstDayOfWeek(1)
                .setDateFormat("dd.MM.yyyy")
                .setMonthNames(List.of(
                        "Januar", "Februar", "März", "April", "Mai", "Juni",
                        "Juli", "August", "September", "Oktober", "November", "Dezember"))
                .setWeekdays(List.of(
                        "Sonntag", "Montag", "Dienstag", "Mittwoch",
                        "Donnerstag", "Freitag", "Samstag"))
                .setWeekdaysShort(List.of("So", "Mo", "Di", "Mi", "Do", "Fr", "Sa"))
                .setToday("Heute")
                .setCancel("Abbrechen"));
    }

    // Erstellt das gemeinsame Formular.
    private Div erstelleFormularKarte() {

        Div karte = erstelleKarte();

        typ.setLabel("Challenge-Typ");
        typ.setItems(ChallengeTyp.values());
        typ.setRequiredIndicatorVisible(true);

        typ.setItemLabelGenerator(wert -> switch (wert) {

            case JAHRESCHALLENGE -> "Jahreschallenge";

            case MONATSCHALLENGE -> "Monatschallenge";

            case TAEGLICHE_CHALLENGE -> "Tägliche Challenge";
        });

        challengeTitel.setRequiredIndicatorVisible(true);
        challengeTitel.setMaxLength(150);
        challengeTitel.setWidthFull();

        challengeBeschreibung.setWidthFull();
        challengeBeschreibung.setMaxLength(2000);

        konfiguriereDatePicker(startdatum);
        konfiguriereDatePicker(enddatum);
        startdatum.setRequiredIndicatorVisible(true);
        enddatum.setRequiredIndicatorVisible(true);

        zielWert.setRequiredIndicatorVisible(true);
        zielWert.setMin(1);
        zielWert.setStepButtonsVisible(true);

        belohnungPunkte.setRequiredIndicatorVisible(true);
        belohnungPunkte.setMin(0);
        belohnungPunkte.setStepButtonsVisible(true);
        belohnungPunkte.setValue(0);

        abzeichenName.setLabel("Abzeichen");

        abzeichenName.setItems(
                "Lesekönig",
                "Monatsheld",
                "Leseroutine"
        );

        abzeichenName.setPlaceholder(
                "Abzeichen auswählen"
        );

        abzeichenName.setWidthFull();

// Ziel und Abzeichen automatisch anpassen.
        typ.addValueChangeListener(event -> {

            ChallengeTyp auswahl = event.getValue();

            if (auswahl == null) {

                zielWert.setLabel("Zielwert");
                abzeichenName.clear();

            } else if (auswahl ==
                    ChallengeTyp.JAHRESCHALLENGE) {

                zielWert.setLabel("Anzahl Bücher");
                abzeichenName.setValue("Lesekönig");

            } else if (auswahl ==
                    ChallengeTyp.MONATSCHALLENGE) {

                zielWert.setLabel("Anzahl Bücher");
                abzeichenName.setValue("Monatsheld");

            } else if (auswahl ==
                    ChallengeTyp.TAEGLICHE_CHALLENGE) {

                zielWert.setLabel("Seiten pro Tag");
                abzeichenName.setValue("Leseroutine");
            }
        });

        FormLayout formular = new FormLayout();

        formular.add(
                typ,
                challengeTitel,
                challengeBeschreibung,
                startdatum,
                enddatum,
                zielWert,
                belohnungPunkte,
                abzeichenName
        );

        formular.setResponsiveSteps(
                new FormLayout.ResponsiveStep("0", 1),
                new FormLayout.ResponsiveStep("600px", 2)
        );

        formular.setColspan(challengeBeschreibung, 2);

        speichern.setText("Challenge erstellen");
        speichern.addClickListener(event -> speichereChallenge());
        abbrechen.setVisible(false);
        abbrechen.addClickListener(event -> {
            formularZuruecksetzen();
            hauptTabs.setSelectedTab(verwaltenTab);
        });

        speichern.getStyle()
                .set("background", "var(--readly-primaer)")
                .set("color", "white")
                .set("border-radius", "8px");


        Paragraph hinweis = new Paragraph(
                "Gelöschte Challenges können wiederhergestellt werden. Teilnahmen und Belohnungen bleiben erhalten."
        );

        hinweis.getStyle()
                .set("color", "var(--readly-text-sekundaer)")
                .set("font-size", "0.875rem");

        HorizontalLayout aktionen = new HorizontalLayout(speichern, abbrechen);
        aktionen.getStyle().set("flex-wrap", "wrap");
        karte.add(formular, aktionen, hinweis);

        return karte;
    }

    // Erstellt die Verwaltung mit Statusfiltern.
    private Div erstelleVerwaltungsKarte() {

        Div karte = erstelleKarte();

        H2 titel = new H2("Challenges verwalten");

        titel.getStyle()
                .set("font-family",
                        "var(--readly-schrift-ueberschrift)")
                .set("color", "var(--readly-text)");

        Paragraph beschreibung = new Paragraph(
                "Hier kannst du Challenges bearbeiten und verwalten."
        );

        beschreibung.getStyle()
                .set("color", "var(--readly-text-sekundaer)");

        challengeGrid.setWidthFull();
        challengeGrid.setAllRowsVisible(true);
        challengeGrid.addComponentColumn(challenge -> {
            boolean aktiv = challengeService.istVerfuegbar(challenge, LocalDate.now());
            return erstelleStatusSymbol(challenge.isGeloescht()
                            ? VaadinIcon.TRASH : aktiv ? VaadinIcon.CHECK_CIRCLE : VaadinIcon.PAUSE,
                    challenge.isGeloescht() ? "Gelöscht" : aktiv ? "Aktiv"
                            : istAbgelaufen(challenge) ? "Abgelaufen" : "Deaktiviert");
        }).setHeader("Status");

// Titel
        challengeGrid
                .addColumn(Lesechallenge::getTitel)
                .setHeader("Titel")
                .setAutoWidth(true)
                .setFlexGrow(2);

// Challenge-Typ
        challengeGrid
                .addColumn(challenge -> {

                    if (challenge.getTyp() == null) {
                        return "—";
                    }

                    return switch (challenge.getTyp()) {

                        case JAHRESCHALLENGE ->
                                "Jahreschallenge";

                        case MONATSCHALLENGE ->
                                "Monatschallenge";

                        case TAEGLICHE_CHALLENGE ->
                                "Täglich";
                    };
                })
                .setHeader("Typ")
                .setAutoWidth(true);

// Zielwert
        challengeGrid
                .addColumn(challenge -> {

                    Integer ziel = challenge.getZielWert();

                    if (ziel == null) {
                        return "—";
                    }

                    if (challenge.getTyp() ==
                            ChallengeTyp.TAEGLICHE_CHALLENGE) {

                        return ziel + " Seiten/Tag";
                    }

                    return ziel + " Bücher";
                })
                .setHeader("Ziel")
                .setAutoWidth(true);

// Startdatum
        challengeGrid
                .addColumn(challenge ->
                        formatiereDatum(
                                challenge.getStartdatum()
                        ))
                .setHeader("Startdatum")
                .setAutoWidth(true);

// Enddatum
        challengeGrid
                .addColumn(challenge ->
                        formatiereDatum(
                                challenge.getEnddatum()
                        ))
                .setHeader("Enddatum")
                .setAutoWidth(true);

// Punkte
        challengeGrid
                .addColumn(Lesechallenge::getBelohnungPunkte)
                .setHeader("Punkte")
                .setAutoWidth(true);

        challengeGrid.addComponentColumn(this::erstelleAktionen)
                .setHeader("Aktionen").setWidth("240px").setFlexGrow(0);
        statusTabs.addSelectedChangeListener(event -> {
            verwaltungsSeite = 0;
            ladeAktiveChallenges();
        });
        verwaltungsAnzahl.getStyle().set("color", "var(--readly-text-sekundaer)");

        Button aktualisieren = symbolButton(VaadinIcon.REFRESH,
                "Liste aktualisieren",
                event -> ladeAktiveChallenges()
        );

        aktualisieren.getStyle()
                .set("color", "var(--readly-primaer)");

        karte.add(
                titel,
                beschreibung,
                statusTabs,
                verwaltungsAnzahl,
                challengeGrid,
                seitennavigation,
                aktualisieren
        );

        return karte;
    }

    // Lädt die gewählte Seite und korrigiert die Seitennummer nach Statusänderungen.
    private void ladeAktiveChallenges() {
        try {
            Tab tab = statusTabs.getSelectedTab();
            Page<Lesechallenge> seite = challengeService.findeAdminChallenges(
                    tab == aktivTab, tab == geloeschtTab, verwaltungsSeite);
            if (verwaltungsSeite >= Math.max(1, seite.getTotalPages())) {
                verwaltungsSeite = Math.max(0, seite.getTotalPages() - 1);
                seite = challengeService.findeAdminChallenges(
                        tab == aktivTab, tab == geloeschtTab, verwaltungsSeite);
            }
            challengeGrid.setItems(seite.getContent());
            verwaltungsAnzahl.setText(seite.getTotalElements() + (seite.getTotalElements() == 1 ? " Challenge" : " Challenges"));
            seitennavigation.aktualisiere(verwaltungsSeite, seite.getTotalPages());
        } catch (RuntimeException ex) {
            challengeGrid.setItems(List.of());
            seitennavigation.aktualisiere(0, 0);
            verwaltungsAnzahl.setText("Liste konnte nicht geladen werden.");
            zeigeFehler(ex.getMessage());
        }
    }

    // Prüft, ob der letzte gültige Tag der Challenge bereits vergangen ist.
    private boolean istAbgelaufen(Lesechallenge challenge) {
        return challenge.getEnddatum() != null && challenge.getEnddatum().isBefore(LocalDate.now());
    }

    // Erstellt die zum Status passenden Aktionen.
    private HorizontalLayout erstelleAktionen(Lesechallenge c) {
        HorizontalLayout aktionen = new HorizontalLayout();
        aktionen.getStyle().set("flex-wrap", "nowrap").set("gap", "4px");
        aktionen.add(symbolButton(VaadinIcon.USERS, "Teilnehmer", e -> zeigeTeilnehmer(c)));
        if (c.isGeloescht()) {
            aktionen.add(symbolButton(VaadinIcon.REFRESH, "Wiederherstellen", e -> bestaetige("Wiederherstellen", c,
                    "Die Challenge wird als deaktiviert wiederhergestellt.",
                    () -> challengeService.stelleChallengeWiederHer(c.getId()))));
        } else {
            aktionen.add(symbolButton(VaadinIcon.EDIT, "Bearbeiten", e -> ladeBearbeitung(c)));
            boolean aktiv = challengeService.istVerfuegbar(c, LocalDate.now());
            String aktion = aktiv ? "Deaktivieren" : "Aktivieren";
            Button aktivierung = symbolButton(aktiv ? VaadinIcon.PAUSE : VaadinIcon.PLAY, aktion,
                    e -> bestaetige(aktion, c, "Teilnahmen und Belohnungen bleiben erhalten.", () -> {
                        if (aktiv) challengeService.deaktiviereChallenge(c.getId());
                        else challengeService.aktiviereChallenge(c.getId());
                    }));
            if (istAbgelaufen(c)) {
                aktivierung.setEnabled(false);
                aktivierung.getElement().setAttribute("title", "Die Challenge ist bereits abgelaufen.");
                aktivierung.getElement().setAttribute("aria-label", "Die Challenge ist bereits abgelaufen.");
            }
            aktionen.add(aktivierung);
            Button loeschen = symbolButton(VaadinIcon.TRASH, "Löschen", e -> bestaetige("Löschen", c,
                    "Die Challenge wird ausgeblendet. Teilnahmen und Belohnungen bleiben erhalten.",
                    () -> challengeService.loescheChallenge(c.getId())));
            loeschen.getStyle().set("color", "#B42318");
            aktionen.add(loeschen);
        }
        return aktionen;
    }

    // Erstellt eine Symbolschaltfläche mit zugänglicher Bezeichnung.
    private Button symbolButton(VaadinIcon symbol, String text, ComponentEventListener<ClickEvent<Button>> listener) {
        Button button = new Button(symbol.create(), listener);
        button.getElement().setAttribute("title", text);
        button.getElement().setAttribute("aria-label", text);
        return button;
    }

    // Erstellt ein Statussymbol mit zugänglicher Bezeichnung.
    private Span erstelleStatusSymbol(VaadinIcon symbol, String text) {
        Span status = new Span(symbol.create());
        status.getElement().setAttribute("title", text);
        status.getElement().setAttribute("role", "img");
        status.getElement().setAttribute("aria-label", text);
        status.getStyle().set("color", "Aktiv".equals(text) ? "var(--lumo-success-text-color)"
                : "Gelöscht".equals(text) ? "var(--lumo-error-text-color)" : "var(--lumo-secondary-text-color)");
        return status;
    }

    // Zeigt einen einheitlichen Bestätigungsdialog an.
    private void bestaetige(String aktion, Lesechallenge c, String hinweis, Runnable operation) {
        ConfirmDialog dialog = new ConfirmDialog();
        dialog.setHeader("Challenge: " + aktion + "?");
        dialog.setText(c.getTitel() + " — " + hinweis);
        dialog.setCancelable(true);
        dialog.setCancelText("Abbrechen");
        dialog.setConfirmText(aktion);
        dialog.setConfirmButtonTheme(aktion.equals("Löschen") ? "error primary" : "primary");
        dialog.addConfirmListener(e -> {
            try {
                operation.run();
                zeigeErfolg("Änderung erfolgreich gespeichert.");
                ladeAktiveChallenges();
            } catch (RuntimeException ex) { zeigeFehler(ex.getMessage()); }
        });
        dialog.open();
    }

    // Zeigt die gespeicherten Teilnahmen einer Challenge an.
    private void zeigeTeilnehmer(Lesechallenge c) {
        try {
            Grid<ChallengeTeilnahme> grid = new Grid<>(ChallengeTeilnahme.class, false);
            grid.addColumn(ChallengeTeilnahme::getBenutzerId).setHeader("Benutzer-ID");
            grid.addColumn(t -> formatiereDatum(t.getBeitrittsdatum())).setHeader("Beitritt");
            grid.addColumn(ChallengeTeilnahme::getStatus).setHeader("Status");
            grid.setItems(challengeService.findeChallengeTeilnahmen(c.getId()));
            Dialog dialog = new Dialog();
            dialog.setHeaderTitle("Teilnehmer: " + c.getTitel());
            dialog.setWidth("700px");
            dialog.setMaxWidth("95vw");
            dialog.add(grid);
            dialog.getFooter().add(new Button("Schließen", e -> dialog.close()));
            dialog.open();
        } catch (RuntimeException ex) { zeigeFehler(ex.getMessage()); }
    }

    // Lädt eine Challenge in das gemeinsame Erstellungs- und Bearbeitungsformular.
    private void ladeBearbeitung(Lesechallenge c) {
        try {
            boolean historie = challengeService.hatChallengeHistorie(c.getId());
            formularZuruecksetzen();
            bearbeitungsId = c.getId();
            typ.setValue(c.getTyp());
            challengeTitel.setValue(c.getTitel());
            challengeBeschreibung.setValue(c.getBeschreibung() == null ? "" : c.getBeschreibung());
            startdatum.setValue(c.getStartdatum());
            enddatum.setValue(c.getEnddatum());
            zielWert.setValue(c.getZielWert());
            belohnungPunkte.setValue(c.getBelohnungPunkte());
            if (c.getAbzeichenName() != null) {
                abzeichenName.setItems(java.util.stream.Stream.of("Lesekönig", "Monatsheld", "Leseroutine", c.getAbzeichenName()).distinct().toList());
                abzeichenName.setValue(c.getAbzeichenName());
            } else abzeichenName.clear();
            setzeBedingungenGesperrt(historie);
            speichern.setText("Änderungen speichern");
            abbrechen.setVisible(true);
            hauptTabs.setSelectedTab(erstellenTab);
        } catch (RuntimeException ex) { zeigeFehler(ex.getMessage()); }
    }

    // Sperrt Bedingungen, sobald eine Teilnahme oder Belohnung existiert.
    private void setzeBedingungenGesperrt(boolean gesperrt) {
        typ.setReadOnly(gesperrt);
        startdatum.setReadOnly(gesperrt);
        enddatum.setReadOnly(gesperrt);
        zielWert.setReadOnly(gesperrt);
        belohnungPunkte.setReadOnly(gesperrt);
        abzeichenName.setReadOnly(gesperrt);
    }

    // Speichert eine neue oder bearbeitete Challenge.
    private void speichereChallenge() {

        typ.setInvalid(typ.getValue() == null);
        challengeTitel.setInvalid(challengeTitel.getValue().isBlank());
        startdatum.setInvalid(startdatum.isEmpty());
        enddatum.setInvalid(enddatum.isEmpty() || (!startdatum.isEmpty() && enddatum.getValue().isBefore(startdatum.getValue())));
        zielWert.setInvalid(zielWert.isEmpty() || zielWert.getValue() <= 0);
        belohnungPunkte.setInvalid(belohnungPunkte.isEmpty() || belohnungPunkte.getValue() < 0);
        if (typ.getValue() == null
                || challengeTitel.isEmpty()
                || challengeTitel.getValue().isBlank()
                || startdatum.isEmpty()
                || enddatum.isEmpty()
                || zielWert.isEmpty()
                || belohnungPunkte.isEmpty()) {

            zeigeFehler(
                    "Bitte alle Pflichtfelder ausfüllen."
            );

            return;
        }

        LocalDate start = startdatum.getValue();
        LocalDate ende = enddatum.getValue();

        if (ende.isBefore(start)) {

            zeigeFehler(
                    "Das Enddatum darf nicht vor " +
                            "dem Startdatum liegen."
            );

            return;
        }

        if (zielWert.getValue() <= 0) {

            zeigeFehler(
                    "Der Zielwert muss größer als null sein."
            );

            return;
        }

        if (belohnungPunkte.getValue() < 0) {

            zeigeFehler(
                    "Belohnungspunkte dürfen nicht negativ sein."
            );

            return;
        }

        try {

            boolean bearbeiten = bearbeitungsId != null;
            if (bearbeiten) {
                challengeService.bearbeiteChallenge(bearbeitungsId, challengeTitel.getValue(),
                        challengeBeschreibung.getValue(), typ.getValue(), start, ende,
                        zielWert.getValue(), belohnungPunkte.getValue(), abzeichenName.getValue());
            } else {
                challengeService.erstelleChallenge(challengeTitel.getValue(), challengeBeschreibung.getValue(),
                        typ.getValue(), start, ende, zielWert.getValue(), belohnungPunkte.getValue(), abzeichenName.getValue());
            }
            zeigeErfolg(bearbeiten ? "Änderungen gespeichert." : "Challenge wurde erfolgreich erstellt!");
            formularZuruecksetzen();
            if (bearbeiten) hauptTabs.setSelectedTab(verwaltenTab);
            ladeAktiveChallenges();

        } catch (RuntimeException exception) {

            zeigeFehler(
                    "Speichern fehlgeschlagen: " +
                            exception.getMessage()
            );
        }
    }

    // Setzt Formular, Bearbeitungsmodus und Validierung zurück.
    private void formularZuruecksetzen() {
        bearbeitungsId = null;
        setzeBedingungenGesperrt(false);
        speichern.setText("Challenge erstellen");
        abbrechen.setVisible(false);
        abzeichenName.setItems("Lesekönig", "Monatsheld", "Leseroutine");
        typ.setInvalid(false);
        challengeTitel.setInvalid(false);
        startdatum.setInvalid(false);
        enddatum.setInvalid(false);
        zielWert.setInvalid(false);
        belohnungPunkte.setInvalid(false);

        typ.clear();
        challengeTitel.clear();
        challengeBeschreibung.clear();

        startdatum.clear();
        enddatum.clear();

        zielWert.clear();

        belohnungPunkte.setValue(0);
        abzeichenName.clear();
    }

    // Formatiert ein Datum.
    private String formatiereDatum(LocalDate datum) {

        if (datum == null) {
            return "—";
        }

        return datum.format(DATUM_FORMAT);
    }

    // Erstellt eine Karte im Readly-Design.
    private Div erstelleKarte() {

        Div karte = new Div();

        karte.setWidthFull();

        karte.getStyle()
                .set("background", "var(--readly-flaeche)")
                .set("border",
                        "1px solid var(--readly-rahmen)")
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
