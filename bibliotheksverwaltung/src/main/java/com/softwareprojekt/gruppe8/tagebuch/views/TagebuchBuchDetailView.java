//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.views;

import com.softwareprojekt.gruppe8.bibliothek.entity.Bibliothekseintrag;
import com.softwareprojekt.gruppe8.bibliothek.entity.Lesestatus;
import com.softwareprojekt.gruppe8.bibliothek.service.BibliothekService;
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
import com.vaadin.flow.component.html.Image;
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
    private final BibliothekService bibliothekService;
    private final TagebuchService tagebuchService;

    private final Image buchcover = new Image();
    private final H1 buchTitel = new H1();
    private final Span buchAutoren = new Span();
    private final Span buchIsbn = new Span();
    private final Span buchSeiten = new Span();
    private final Span fortschrittText = new Span();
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

    private final Button gelesenButton = new Button("Buch als gelesen markieren");
    private final Span gelesenHinweis = new Span("✓ Buch gelesen");

    private Long buchId;
    private Tagebucheintrag eintragInBearbeitung;

    // Initialisiert TagebuchBuchDetailView.
    public TagebuchBuchDetailView(
            AuthenticatedUser authenticatedUser,
            BibliothekService bibliothekService,
            TagebuchService tagebuchService) {

        this.authenticatedUser = authenticatedUser;
        this.bibliothekService = bibliothekService;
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

        gelesenButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SUCCESS);
        gelesenButton.setVisible(false);
        gelesenButton.addClickListener(event -> markiereBuchAlsGelesen());
        gelesenHinweis.setVisible(false);
        gelesenHinweis.getStyle().set("color", "var(--lumo-success-text-color)");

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

        add(zurueck, erstelleBuchkopf(), fortschrittTitel,
                statistik, fortschrittText, balkenHintergrund, gelesenButton, gelesenHinweis, formular,
                new H2("Meine Einträge"), eintragsListe);
    }

    // Erstellt den Buchkopf mit Cover und Buchinformationen.
    private VerticalLayout erstelleBuchkopf() {
        buchcover.setWidth("130px");
        buchcover.setHeight("195px");
        buchcover.getStyle()
                .set("object-fit", "contain")
                .set("border-radius", "8px")
                .set("flex-shrink", "0");
        buchcover.getElement().setAttribute("onerror",
                "this.onerror=null;this.src='/images/cover-placeholder.png';");

        VerticalLayout buchinformationen = new VerticalLayout(
                buchAutoren, buchIsbn, buchSeiten);
        buchinformationen.setPadding(false);
        buchinformationen.setSpacing(false);
        buchinformationen.getStyle().set("min-width", "0");

        HorizontalLayout buchdetails = new HorizontalLayout(buchcover, buchinformationen);
        buchdetails.setWidthFull();
        buchdetails.setSpacing(true);
        buchdetails.setAlignItems(Alignment.START);
        buchdetails.setFlexGrow(1, buchinformationen);
        buchdetails.getStyle().set("flex-wrap", "nowrap");

        VerticalLayout buchkopf = new VerticalLayout(buchTitel, buchdetails);
        buchkopf.setWidthFull();
        buchkopf.setPadding(false);
        buchkopf.setSpacing(true);
        return buchkopf;
    }

    // Lädt das Buch anhand der ID aus der URL.
    @Override
    public void setParameter(BeforeEvent event, Long parameter) {
        if (parameter == null || parameter <= 0) {
            event.rerouteTo(TagebuchView.class);
            return;
        }

        buchId = parameter;
        ladeInhalt();
    }

    // Ermittelt den angemeldeten Benutzer.
    private User ermittleBenutzer() {
        return authenticatedUser.get()
                .orElseThrow(() -> new AccessDeniedException(
                        "Bitte melde dich zuerst an."));
    }

    // Lädt ein Buch aus der eigenen Bibliothek.
    private Buch ermittleEigenesBuch(User benutzer) {
        return bibliothekService.getBibliothek(benutzer).stream()
                .map(Bibliothekseintrag::getBuch)
                .filter(Objects::nonNull)
                .filter(buch -> buchId.equals(buch.getId()))
                .findFirst()
                .orElseThrow(() -> new AccessDeniedException(
                        "Dieses Buch gehört nicht zu deiner Bibliothek."));
    }

    // Aktualisiert Buchdetails, Lesefortschritt und Einträge.
    private void ladeInhalt() {
        User benutzer = ermittleBenutzer();
        Buch buch = ermittleEigenesBuch(benutzer);
        Long benutzerId = benutzer.getId();

        if (benutzerId == null) {
            throw new AccessDeniedException("Ungültiger Benutzer.");
        }

        buchTitel.setText(buch.getTitel() == null ? "Ohne Titel" : buch.getTitel());
        buchcover.setAlt("Buchcover: " + buchTitel.getText());
        buchcover.setSrc(buch.getCoverUrl());

        buchAutoren.setText("Autor(en): " + tagebuchService.ermittleAutoren(benutzerId, buchId));
        buchIsbn.setText("ISBN: " + (buch.getIsbn() == null || buch.getIsbn().isBlank()
                ? "Unbekannt" : buch.getIsbn()));

        int geleseneSeiten = tagebuchService
                .berechneGesamtseitenFuerBuch(benutzerId, buchId);
        int heuteGelesen = tagebuchService
                .berechneTagesseitenFuerBuch(benutzerId, buchId);

        gesamt.setText(geleseneSeiten + " Seiten");
        heute.setText(heuteGelesen + " Seiten");

        Integer seitenzahl = buch.getSeitenzahl();
        buchSeiten.setText("Gesamtseiten: " + (seitenzahl != null && seitenzahl > 0 ? seitenzahl : "Unbekannt"));
        if (seitenzahl != null && seitenzahl > 0) {
            verbleibend.setText(Math.max(0, seitenzahl - geleseneSeiten) + " Seiten");
            double prozent = Math.min(100.0, 100.0 * geleseneSeiten / seitenzahl);
            fortschrittText.setText(String.format(Locale.GERMAN, "%d / %d Seiten · %.1f %% gelesen", geleseneSeiten, seitenzahl, prozent));
            fortschrittsBalken.getStyle().set("width", prozent + "%");
        } else {
            fortschrittText.setText("Lesefortschritt nicht berechenbar");
            verbleibend.setText("Unbekannt");
            fortschrittsBalken.getStyle().set("width", "0%");
        }

        boolean bereitsGelesen = bibliothekService.getBibliothek(benutzer).stream()
                .anyMatch(e -> e.getBuch() != null && buchId.equals(e.getBuch().getId())
                        && e.getLesestatus() == Lesestatus.GELESEN);
        boolean vollstaendig = seitenzahl != null && seitenzahl > 0
                && geleseneSeiten == seitenzahl;
        gelesenButton.setVisible(vollstaendig && !bereitsGelesen);
        gelesenHinweis.setVisible(bereitsGelesen);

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

    // Speichert den Lesestatus und aktualisiert die Anzeige nach erfolgreichem Abschluss.
    private void markiereBuchAlsGelesen() {
        gelesenButton.setEnabled(false);
        try {
            tagebuchService.markiereBuchAlsGelesen(ermittleBenutzer().getId(), buchId);
        } catch (RuntimeException exception) {
            zeigeFehler(exception.getMessage());
            return;
        } finally {
            gelesenButton.setEnabled(true);
        }
        zeigeErfolg("Buch erfolgreich als gelesen markiert.");
        ladeInhalt();
    }

    // Prüft und speichert einen neuen oder bearbeiteten Eintrag.
    private void speichereEintrag() {
        LocalDate ausgewaehltesDatum = datum.getValue();
        Integer neueSeiten = seiten.getValue();

        datum.setInvalid(ausgewaehltesDatum == null || ausgewaehltesDatum.isAfter(LocalDate.now()));
        seiten.setInvalid(neueSeiten == null || neueSeiten <= 0);
        if (ausgewaehltesDatum == null || ausgewaehltesDatum.isAfter(LocalDate.now())
                || neueSeiten == null || neueSeiten <= 0) {
            zeigeFehler("Bitte ein gültiges Datum und eine positive Seitenzahl eingeben.");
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
            seiten.setInvalid(true);
            zeigeFehler("Die Summe der gelesenen Seiten überschreitet die Buchlänge.");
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
            zeigeErfolg("Leseeintrag gespeichert.");

        } catch (RuntimeException exception) {
            zeigeFehler(exception.getMessage());
        }
    }

    // Erstellt eine Karte mit Bearbeiten- und Löschen-Aktion.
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

    // Löscht einen Eintrag nach Bestätigung.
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
                zeigeErfolg("Leseeintrag gelöscht.");
            } catch (RuntimeException exception) {
                zeigeFehler(exception.getMessage());
            }
        });
        dialog.open();
    }

    // Setzt das Eingabeformular zurück.
    private void formularZuruecksetzen() {
        eintragInBearbeitung = null;
        datum.setValue(LocalDate.now());
        seiten.clear();
        notiz.clear();
        datum.setInvalid(false);
        seiten.setInvalid(false);
        speichernButton.setText("Eintrag speichern");
        abbrechenButton.setVisible(false);
    }

    // Erstellt eine Karte für einen Statistikwert.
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

    // Erstellt eine Karte im Readly-Design.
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
    // Zeigt eine grüne Erfolgsmeldung an.
    private void zeigeErfolg(String nachricht) {
        Notification.show(nachricht).addThemeVariants(com.vaadin.flow.component.notification.NotificationVariant.LUMO_SUCCESS);
    }

    // Zeigt eine rote Fehlermeldung an.
    private void zeigeFehler(String nachricht) {
        Notification.show(nachricht == null ? "Ein Fehler ist aufgetreten." : nachricht).addThemeVariants(com.vaadin.flow.component.notification.NotificationVariant.LUMO_ERROR);
    }
}