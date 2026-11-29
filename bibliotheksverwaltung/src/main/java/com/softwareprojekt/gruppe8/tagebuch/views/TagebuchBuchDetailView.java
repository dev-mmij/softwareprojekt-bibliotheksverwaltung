package com.softwareprojekt.gruppe8.tagebuch.views;

import com.softwareprojekt.gruppe8.bibliothek.entity.Bibliothekseintrag;
import com.softwareprojekt.gruppe8.bibliothek.repository.BibliothekseintragRepository;
import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.softwareprojekt.gruppe8.tagebuch.domain.Tagebucheintrag;
import com.softwareprojekt.gruppe8.tagebuch.service.TagebuchService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Route(value = "tagebuch/buch", layout = MainLayout.class)
@PermitAll
public class TagebuchBuchDetailView extends VerticalLayout implements HasUrlParameter<Long> {

    private final AuthenticatedUser authenticatedUser;
    private final BibliothekseintragRepository bibliothekRepository;
    private final TagebuchService tagebuchService;

    private final H1 buchTitel = new H1();
    private final Span gesamt = new Span();
    private final Span heute = new Span();
    private final Span verbleibend = new Span();
    private final Div fortschrittsBalken = new Div();
    private final VerticalLayout eintragsListe = new VerticalLayout();

    private final DatePicker datum = new DatePicker("Datum");
    private final IntegerField seiten = new IntegerField("Gelesene Seiten");
    private final TextArea notiz = new TextArea("Notiz (optional)");
    private final Button speichernButton = new Button("Eintrag speichern");
    private final Button abbrechenButton = new Button("Abbrechen");

    private Long buchId;
    private Tagebucheintrag eintragInBearbeitung;

    // KONSTRUKTOR

    public TagebuchBuchDetailView(
            AuthenticatedUser authenticatedUser,
            BibliothekseintragRepository bibliothekRepository,
            TagebuchService tagebuchService) {

        this.authenticatedUser = authenticatedUser;
        this.bibliothekRepository = bibliothekRepository;
        this.tagebuchService = tagebuchService;

        setWidthFull();
        setMaxWidth("1000px");
        setPadding(true);
        setSpacing(true);
        getStyle().set("margin", "0 auto");

        buchTitel.getStyle()
                .set("font-family", "var(--readly-schrift-ueberschrift)")
                .set("color", "var(--readly-text)");

        Button zurueck = new Button("← Mein Lesetagebuch",
                event -> getUI().ifPresent(ui -> ui.navigate(TagebuchView.class)));

        H2 fortschrittTitel = new H2("Mein Lesefortschritt");
        HorizontalLayout statistik = new HorizontalLayout(
                erstelleStatistikKarte("Insgesamt", gesamt),
                erstelleStatistikKarte("Heute", heute),
                erstelleStatistikKarte("Noch offen", verbleibend));
        statistik.setWidthFull();
        statistik.getChildren().forEach(komponente -> statistik.setFlexGrow(1, komponente));

        Div balkenHintergrund = new Div(fortschrittsBalken);
        balkenHintergrund.setWidthFull();
        balkenHintergrund.getStyle()
                .set("height", "8px")
                .set("background", "var(--readly-rahmen)")
                .set("border-radius", "8px")
                .set("overflow", "hidden");
        fortschrittsBalken.getStyle()
                .set("height", "100%")
                .set("background", "var(--readly-primaer)");

        H2 formularTitel = new H2("Leseeintrag hinzufügen");
        datum.setValue(LocalDate.now());
        datum.setMax(LocalDate.now());
        datum.setLocale(Locale.GERMAN);
        datum.setRequiredIndicatorVisible(true);

        seiten.setMin(1);
        seiten.setStepButtonsVisible(true);
        seiten.setRequiredIndicatorVisible(true);
        notiz.setMaxLength(2000);
        notiz.setWidthFull();

        speichernButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        speichernButton.addClickListener(event -> speichereEintrag());
        abbrechenButton.setVisible(false);
        abbrechenButton.addClickListener(event -> formularZuruecksetzen());

        HorizontalLayout formularAktionen = new HorizontalLayout(
                speichernButton, abbrechenButton);
        VerticalLayout formular = new VerticalLayout(
                formularTitel, datum, seiten, notiz, formularAktionen);
        formular.setPadding(false);
        formular.setWidthFull();

        eintragsListe.setPadding(false);
        eintragsListe.setWidthFull();

        add(zurueck, buchTitel, fortschrittTitel,
                statistik, balkenHintergrund, formular,
                new H2("Meine Einträge"), eintragsListe);
    }

    // BUCH AUS DER URL LADEN

    @Override
    public void setParameter(BeforeEvent event, Long parameter) {
        if (parameter == null || parameter <= 0) {
            event.rerouteTo(TagebuchView.class);
            return;
        }

        buchId = parameter;
        ladeInhalt();
    }

    // ANGEMELDETEN BENUTZER ERMITTELN

    private User ermittleBenutzer() {
        return authenticatedUser.get()
                .orElseThrow(() -> new AccessDeniedException(
                        "Bitte melde dich zuerst an."));
    }

    // ZUGRIFF NUR AUF BÜCHER DER EIGENEN BIBLIOTHEK

    private Buch ermittleEigenesBuch(User benutzer) {
        return bibliothekRepository.findByBenutzer(benutzer).stream()
                .map(Bibliothekseintrag::getBuch)
                .filter(Objects::nonNull)
                .filter(buch -> buchId.equals(buch.getId()))
                .findFirst()
                .orElseThrow(() -> new AccessDeniedException(
                        "Dieses Buch gehört nicht zu deiner Bibliothek."));
    }

    // LESESTATISTIK UND EINTRÄGE AKTUALISIEREN

    private void ladeInhalt() {
        User benutzer = ermittleBenutzer();
        Buch buch = ermittleEigenesBuch(benutzer);
        Long benutzerId = benutzer.getId();

        if (benutzerId == null) {
            throw new AccessDeniedException("Ungültiger Benutzer.");
        }

        buchTitel.setText(buch.getTitel() == null ? "Ohne Titel" : buch.getTitel());

        int geleseneSeiten = tagebuchService
                .berechneGesamtseitenFuerBuch(benutzerId, buchId);
        int heuteGelesen = tagebuchService
                .berechneTagesseitenFuerBuch(benutzerId, buchId);

        gesamt.setText(geleseneSeiten + " Seiten");
        heute.setText(heuteGelesen + " Seiten");

        Integer seitenzahl = buch.getSeitenzahl();
        if (seitenzahl != null && seitenzahl > 0) {
            verbleibend.setText(Math.max(0, seitenzahl - geleseneSeiten) + " Seiten");
            double prozent = Math.min(100.0, 100.0 * geleseneSeiten / seitenzahl);
            fortschrittsBalken.getStyle().set("width", prozent + "%");
        } else {
            verbleibend.setText("Unbekannt");
            fortschrittsBalken.getStyle().set("width", "0%");
        }

        eintragsListe.removeAll();
        List<Tagebucheintrag> eintraege =
                tagebuchService.findeEintraegeFuerBuch(benutzerId, buchId);

        if (eintraege.isEmpty()) {
            eintragsListe.add(new Paragraph("Für dieses Buch gibt es noch keine Einträge."));
            return;
        }

        for (Tagebucheintrag eintrag : eintraege) {
            eintragsListe.add(erstelleEintragsKarte(eintrag));
        }
    }

    // EINTRAG HINZUFÜGEN ODER BEARBEITEN

    private void speichereEintrag() {
        LocalDate ausgewaehltesDatum = datum.getValue();
        Integer neueSeiten = seiten.getValue();

        if (ausgewaehltesDatum == null || ausgewaehltesDatum.isAfter(LocalDate.now())
                || neueSeiten == null || neueSeiten <= 0) {
            Notification.show("Bitte ein gültiges Datum und eine positive Seitenzahl eingeben.");
            return;
        }

        User benutzer = ermittleBenutzer();
        Buch buch = ermittleEigenesBuch(benutzer);
        Long benutzerId = benutzer.getId();

        // Bereits gespeicherte Seiten beim Bearbeiten nicht doppelt zählen
        int bisher = tagebuchService.berechneGesamtseitenFuerBuch(benutzerId, buchId);
        int alterWert = eintragInBearbeitung == null ? 0
                : Objects.requireNonNullElse(eintragInBearbeitung.getGeleseneSeiten(), 0);
        long neuerGesamtstand = (long) bisher - alterWert + neueSeiten;
        Integer seitenzahl = buch.getSeitenzahl();

        if (seitenzahl != null && seitenzahl > 0 && neuerGesamtstand > seitenzahl) {
            Notification.show("Die Summe der gelesenen Seiten überschreitet die Buchlänge.");
            return;
        }

        try {
            String text = notiz.getValue() == null ? "" : notiz.getValue().trim();

            if (eintragInBearbeitung == null) {
                tagebuchService.erstelleEintrag(
                        benutzerId, buch, ausgewaehltesDatum, text, neueSeiten);
            } else {
                tagebuchService.aktualisiereEintrag(
                        eintragInBearbeitung.getId(), benutzerId,
                        buch, ausgewaehltesDatum, text, neueSeiten);
            }

            formularZuruecksetzen();
            ladeInhalt();
            Notification.show("Leseeintrag gespeichert.");

        } catch (IllegalArgumentException exception) {
            Notification.show(exception.getMessage());
        }
    }

    // EINTRÄGE MIT BEARBEITEN UND LÖSCHEN ANZEIGEN

    private Div erstelleEintragsKarte(Tagebucheintrag eintrag) {
        Div karte = erstelleKarte();
        String datumText = eintrag.getDatum().format(
                DateTimeFormatter.ofPattern("dd.MM.yyyy"));

        Span titel = new Span(datumText + " · " + eintrag.getGeleseneSeiten() + " Seiten");
        titel.getStyle().set("font-weight", "600");
        karte.add(titel);

        if (eintrag.getNotiz() != null && !eintrag.getNotiz().isBlank()) {
            karte.add(new Paragraph(eintrag.getNotiz()));
        }

        Button bearbeiten = new Button("Bearbeiten", event -> {
            eintragInBearbeitung = eintrag;
            datum.setValue(eintrag.getDatum());
            seiten.setValue(eintrag.getGeleseneSeiten());
            notiz.setValue(eintrag.getNotiz() == null ? "" : eintrag.getNotiz());
            speichernButton.setText("Änderungen speichern");
            abbrechenButton.setVisible(true);
            datum.focus();
        });

        Button loeschen = new Button("Löschen", event -> bestaetigeLoeschen(eintrag));
        loeschen.addThemeVariants(ButtonVariant.LUMO_ERROR);
        karte.add(new HorizontalLayout(bearbeiten, loeschen));

        return karte;
    }

    // LÖSCHEN ERST NACH BESTÄTIGUNG

    private void bestaetigeLoeschen(Tagebucheintrag eintrag) {
        ConfirmDialog dialog = new ConfirmDialog();
        dialog.setHeader("Leseeintrag löschen?");
        dialog.setText("Der Eintrag wird dauerhaft gelöscht.");
        dialog.setCancelable(true);
        dialog.setConfirmText("Löschen");
        dialog.setConfirmButtonTheme("error primary");
        dialog.addConfirmListener(event -> {
            User benutzer = ermittleBenutzer();
            ermittleEigenesBuch(benutzer);

            try {
                tagebuchService.loescheEintrag(eintrag.getId(), benutzer.getId());
                formularZuruecksetzen();
                ladeInhalt();
                Notification.show("Leseeintrag gelöscht.");
            } catch (IllegalArgumentException exception) {
                Notification.show(exception.getMessage());
            }
        });
        dialog.open();
    }

    // FORMULAR ZURÜCKSETZEN

    private void formularZuruecksetzen() {
        eintragInBearbeitung = null;
        datum.setValue(LocalDate.now());
        seiten.clear();
        notiz.clear();
        speichernButton.setText("Eintrag speichern");
        abbrechenButton.setVisible(false);
    }

    // READLY-DESIGN

    private Div erstelleStatistikKarte(String bezeichnung, Span wert) {
        Div karte = erstelleKarte();
        Span label = new Span(bezeichnung);
        label.getStyle()
                .set("display", "block")
                .set("color", "var(--readly-text-sekundaer)");
        wert.getStyle().set("font-size", "1.25rem").set("font-weight", "600");
        karte.add(label, wert);
        return karte;
    }

    private Div erstelleKarte() {
        Div karte = new Div();
        karte.setWidthFull();
        karte.getStyle()
                .set("background", "var(--readly-flaeche)")
                .set("border", "1px solid var(--readly-rahmen)")
                .set("border-radius", "16px")
                .set("padding", "20px")
                .set("box-sizing", "border-box");
        return karte;
    }
}