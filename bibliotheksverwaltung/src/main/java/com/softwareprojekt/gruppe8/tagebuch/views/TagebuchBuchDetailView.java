//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.views;

import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.softwareprojekt.gruppe8.tagebuch.domain.Tagebucheintrag;
import com.softwareprojekt.gruppe8.tagebuch.service.TagebuchService;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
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
import java.util.Objects;
import java.util.Locale;

@Route(value = "tagebuch/buch", layout = MainLayout.class)
@PermitAll
@StyleSheet("context://styles/tagebuch/tagebuch-common.css")
@StyleSheet("context://styles/tagebuch/tagebuch-buchdetails.css")
public class TagebuchBuchDetailView extends VerticalLayout implements HasUrlParameter<Long> {

    private final AuthenticatedUser authenticatedUser;
    private Long angezeigterBenutzerId;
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

    private final H2 formularTitel = new H2("Leseeintrag hinzufügen");
    private final DatePicker datum = new DatePicker("Datum");
    private final IntegerField seiten = new IntegerField("Gelesene Seiten");
    private final TextArea notiz = new TextArea("Notiz (optional)");
    private final Button speichernButton = new Button("Eintrag speichern");
    private final Button abbrechenButton = new Button("Abbrechen");

    private final Button gelesenButton = new Button("Buch als gelesen markieren");
    private final Span gelesenHinweis = new Span("✓ Buch gelesen");

    private VerticalLayout formular;
    private FormLayout formularFelder;
    private boolean inBibliothek;
    private boolean bereitsGelesen;
    private Long buchId;
    private Tagebucheintrag eintragInBearbeitung;

    // Initialisiert TagebuchBuchDetailView.
    public TagebuchBuchDetailView(
            AuthenticatedUser authenticatedUser,
            TagebuchService tagebuchService) {

        this.authenticatedUser = authenticatedUser;
        this.tagebuchService = tagebuchService;

        VerticalLayout seitenContainer = ReadlyUi.erstelleSeitenContainer(this, "tagebuch-buch");

        buchTitel.addClassName("tagebuch-buch-titel");

        Button zurueck = new Button("← Mein Lesetagebuch",
                event -> getUI().ifPresent(ui -> ui.navigate(TagebuchView.class)));

        H2 fortschrittTitel = new H2("Mein Lesefortschritt");
        HorizontalLayout statistik = new HorizontalLayout(
                erstelleStatistikKarte("Insgesamt", gesamt),
                erstelleStatistikKarte("Heute", heute),
                erstelleStatistikKarte("Noch offen", verbleibend));
        statistik.setWidthFull();
        ReadlyUi.konfiguriereKennzahlen(statistik, "tagebuch-buch");

        Div balkenHintergrund = new Div(fortschrittsBalken);
        balkenHintergrund.setWidthFull();
        balkenHintergrund.addClassName("tagebuch-buch-balken-hintergrund");
        fortschrittsBalken.addClassName("tagebuch-buch-fortschrittsfuellung");

        gelesenButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SUCCESS);
        gelesenButton.setVisible(false);
        gelesenButton.addClickListener(event -> markiereBuchAlsGelesen());
        gelesenHinweis.setVisible(false);
        gelesenHinweis.addClassName("tagebuch-buch-gelesen-hinweis");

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
        formularAktionen.addClassName("tagebuch-buch-formular-aktionen");
        // Ordnet Datum und gelesene Seiten nebeneinander an.
        formularFelder = new FormLayout(datum, seiten);
        formularFelder.setWidthFull();
        formularFelder.setResponsiveSteps(
                new FormLayout.ResponsiveStep("0", 1),
                new FormLayout.ResponsiveStep("500px", 2));
        datum.setWidthFull();
        seiten.setWidthFull();

        formular = new VerticalLayout(
                formularTitel, formularFelder, notiz, formularAktionen);
        formular.setPadding(false);
        formular.setWidthFull();

        eintragsListe.setPadding(false);
        eintragsListe.setWidthFull();

        seitenContainer.add(zurueck, erstelleBuchkopf(), fortschrittTitel,
                statistik, fortschrittText, balkenHintergrund, gelesenButton, gelesenHinweis, formular,
                new H2("Meine Einträge"), eintragsListe);
    }

    // Erstellt den Buchkopf mit Cover und Buchinformationen.
    private VerticalLayout erstelleBuchkopf() {
        buchcover.addClassName("tagebuch-buch-cover");
        buchcover.getElement().setAttribute("onerror",
                "this.onerror=null;this.src='/images/cover-placeholder.png';");

        VerticalLayout buchinformationen = new VerticalLayout(
                buchAutoren, buchIsbn, buchSeiten);
        buchinformationen.setPadding(false);
        buchinformationen.setSpacing(false);
        buchinformationen.addClassName("tagebuch-buch-buchinformationen");

        HorizontalLayout buchdetails = new HorizontalLayout(buchcover, buchinformationen);
        buchdetails.setWidthFull();
        buchdetails.setSpacing(true);
        buchdetails.setAlignItems(Alignment.START);
        buchdetails.addClassName("tagebuch-buch-buchdetails");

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
        formularZuruecksetzen();
        ladeInhalt();
    }

    // Ermittelt den angemeldeten Benutzer.
    private User ermittleBenutzer() {
        return authenticatedUser.get()
                .orElseThrow(() -> new AccessDeniedException(
                        "Bitte melde dich zuerst an."));
    }

    // Verhindert Änderungen aus einer veralteten Benutzeransicht.
    private User pruefeAngezeigtenBenutzer() {
        User benutzer = ermittleBenutzer();
        if (!Objects.equals(angezeigterBenutzerId, benutzer.getId())) {
            formularZuruecksetzen();
            ladeInhalt();
            throw new AccessDeniedException("Benutzer gewechselt. Bitte wiederhole die Aktion.");
        }
        return benutzer;
    }

    // Lädt ein Buch aus der eigenen Bibliothek.
    private Buch ermittleEigenesBuch(User benutzer) {
        return tagebuchService.ermittleEigenesBuch(benutzer.getId(), buchId);
    }

    // Aktualisiert Buchdetails, Lesefortschritt und Einträge.
    private void ladeInhalt() {
        eintragsListe.removeAll();
        inBibliothek = false;
        bereitsGelesen = false;
        formular.setVisible(false);
        gelesenButton.setVisible(false);
        gelesenHinweis.setVisible(false);
        User benutzer = ermittleBenutzer();
        if (!Objects.equals(angezeigterBenutzerId, benutzer.getId())) {
            formularZuruecksetzen();
        }
        angezeigterBenutzerId = null;
        buchTitel.setText("");
        buchAutoren.setText("");
        buchIsbn.setText("");
        buchSeiten.setText("");
        buchcover.setSrc("/images/cover-placeholder.png");
        buchcover.setAlt("Buchcover");
        gesamt.setText("—");
        heute.setText("—");
        verbleibend.setText("—");
        fortschrittText.setText("");
        fortschrittsBalken.getElement().getStyle().set("--tagebuch-fortschritt", "0%");
        Long benutzerId = benutzer.getId();

        if (benutzerId == null) {
            throw new AccessDeniedException("Ungültiger Benutzer.");
        }

        var details = tagebuchService.ladeBuchdetails(benutzerId, buchId);
        Buch buch = details.buch();
        inBibliothek = details.inBibliothek();
        formular.setVisible(inBibliothek);
        angezeigterBenutzerId = benutzerId;
        buchTitel.setText(buch.getTitel() == null ? "Ohne Titel" : buch.getTitel());
        buchcover.setAlt("Buchcover: " + buchTitel.getText());
        buchcover.setSrc(buch.getCoverUrl());

        buchAutoren.setText("Autor(en): " + details.autoren());
        buchIsbn.setText("ISBN: " + (buch.getIsbn() == null || buch.getIsbn().isBlank()
                ? "Unbekannt" : buch.getIsbn()));

        int dokumentierteSeiten = details.geleseneSeiten();
        int heuteGelesen = details.heuteGelesen();
        bereitsGelesen = details.bereitsGelesen();
        aktualisiereFormularmodus();
        Integer seitenzahl = buch.getSeitenzahl();
        // Der Bibliotheksstatus bestätigt den Abschluss auch ohne Tagebucheinträge.
        // Die Tagessumme und die gespeicherten Einträge bleiben unverändert.
        int geleseneSeiten = bereitsGelesen && seitenzahl != null && seitenzahl > 0
                ? seitenzahl : dokumentierteSeiten;
        gesamt.setText(bereitsGelesen && (seitenzahl == null || seitenzahl <= 0)
                ? "Unbekannt" : geleseneSeiten + " Seiten");
        heute.setText(heuteGelesen + " Seiten");

        buchSeiten.setText("Gesamtseiten: " + (seitenzahl != null && seitenzahl > 0 ? seitenzahl : "Unbekannt"));
        if (seitenzahl != null && seitenzahl > 0) {
            verbleibend.setText(tagebuchService.berechneRestseiten(geleseneSeiten, seitenzahl) + " Seiten");
            double prozent = tagebuchService.berechneLesefortschritt(geleseneSeiten, seitenzahl);
            fortschrittText.setText(String.format(Locale.GERMAN, "%d / %d Seiten · %.1f %% gelesen", geleseneSeiten, seitenzahl, prozent));
            fortschrittsBalken.getElement().getStyle().set("--tagebuch-fortschritt", prozent + "%");
        } else if (bereitsGelesen) {
            fortschrittText.setText("100 % gelesen · Gesamtseiten unbekannt");
            verbleibend.setText("0 Seiten");
            fortschrittsBalken.getElement().getStyle().set("--tagebuch-fortschritt", "100%");
        } else {
            fortschrittText.setText("Lesefortschritt nicht berechenbar");
            verbleibend.setText("Unbekannt");
            fortschrittsBalken.getElement().getStyle().set("--tagebuch-fortschritt", "0%");
        }

        boolean vollstaendig = tagebuchService.istVollstaendigGelesen(dokumentierteSeiten, seitenzahl);
        gelesenButton.setVisible(inBibliothek && vollstaendig && !bereitsGelesen);
        gelesenHinweis.setVisible(bereitsGelesen);

        eintragsListe.removeAll();
        List<Tagebucheintrag> eintraege = details.eintraege();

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
            tagebuchService.markiereBuchAlsGelesen(pruefeAngezeigtenBenutzer().getId(), buchId);
        } catch (RuntimeException exception) {
            ReadlyUi.zeigeFehler(exception.getMessage());
            return;
        } finally {
            gelesenButton.setEnabled(true);
        }
        ReadlyUi.zeigeErfolg("Buch erfolgreich als gelesen markiert.");
        ladeInhalt();
    }

    // Prüft und speichert einen neuen oder bearbeiteten Eintrag.
    private void speichereEintrag() {
        LocalDate ausgewaehltesDatum = datum.getValue();
        boolean reineNotiz = istReineNotiz();
        Integer neueSeiten = reineNotiz ? Integer.valueOf(0)
                : bereitsGelesen && eintragInBearbeitung != null
                ? eintragInBearbeitung.getGeleseneSeiten() : seiten.getValue();
        String text = notiz.getValue() == null ? "" : notiz.getValue().trim();

        boolean datumUngueltig = ausgewaehltesDatum == null || ausgewaehltesDatum.isAfter(LocalDate.now());
        boolean seitenUngueltig = !reineNotiz && (neueSeiten == null || neueSeiten <= 0);
        boolean notizUngueltig = reineNotiz && text.isBlank();
        datum.setInvalid(datumUngueltig);
        seiten.setInvalid(seitenUngueltig);
        notiz.setInvalid(notizUngueltig);
        if (datumUngueltig || seitenUngueltig || notizUngueltig) {
            ReadlyUi.zeigeFehler(reineNotiz ? "Bitte ein gültiges Datum und eine Notiz eingeben."
                    : "Bitte ein gültiges Datum und eine positive Seitenzahl eingeben.");
            return;
        }

        try {
            User benutzer = pruefeAngezeigtenBenutzer();
            Buch buch = ermittleEigenesBuch(benutzer);
            Long benutzerId = benutzer.getId();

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
            ReadlyUi.zeigeErfolg(reineNotiz ? "Notiz gespeichert." : "Leseeintrag gespeichert.");

        } catch (RuntimeException exception) {
            if ("Die Summe der gelesenen Seiten überschreitet die Buchlänge.".equals(exception.getMessage())) {
                seiten.setInvalid(true);
            }
            ReadlyUi.zeigeFehler(exception.getMessage());
        }
    }

    // Erstellt eine Karte mit Bearbeiten- und Löschen-Aktion.
    private Div erstelleEintragsKarte(Tagebucheintrag eintrag) {
        Div karte = ReadlyUi.erstelleKarte("tagebuch-buch-karte", true);
        String datumText = eintrag.getDatum().format(
                DateTimeFormatter.ofPattern("dd.MM.yyyy"));

        boolean reineNotiz = Objects.equals(eintrag.getGeleseneSeiten(), 0);
        Span titel = new Span(datumText + " · " + (reineNotiz ? "Notiz"
                : eintrag.getGeleseneSeiten() + (Objects.equals(eintrag.getGeleseneSeiten(), 1) ? " Seite" : " Seiten")));
        titel.addClassName("tagebuch-buch-eintragstitel");
        karte.add(titel);

        if (eintrag.getNotiz() != null && !eintrag.getNotiz().isBlank()) {
            karte.add(new Paragraph(eintrag.getNotiz()));
        }

        // Zeigt historische Einträge entfernter Bücher ohne Änderungsaktionen.
        if (!inBibliothek) return karte;

        Button bearbeiten = new Button("Bearbeiten", event -> {
            pruefeAngezeigtenBenutzer();
            eintragInBearbeitung = eintrag;
            datum.setValue(eintrag.getDatum());
            seiten.setValue(eintrag.getGeleseneSeiten());
            notiz.setValue(eintrag.getNotiz() == null ? "" : eintrag.getNotiz());
            aktualisiereFormularmodus();
            abbrechenButton.setVisible(true);
            notiz.focus();
        });

        Button loeschen = new Button("Löschen", event -> bestaetigeLoeschen(eintrag));
        loeschen.addThemeVariants(ButtonVariant.LUMO_ERROR);
        HorizontalLayout aktionen = new HorizontalLayout(bearbeiten, loeschen);
        aktionen.addClassName("tagebuch-buch-eintragsaktionen");
        karte.add(aktionen);

        return karte;
    }

    // Löscht einen Eintrag nach Bestätigung.
    private void bestaetigeLoeschen(Tagebucheintrag eintrag) {
        ConfirmDialog dialog = new ConfirmDialog();
        dialog.setHeader(Objects.equals(eintrag.getGeleseneSeiten(), 0)
                ? "Notiz löschen?" : "Leseeintrag löschen?");
        dialog.setText("Der Eintrag wird dauerhaft gelöscht.");
        dialog.setCancelable(true);
        dialog.setConfirmText("Löschen");
        dialog.setConfirmButtonTheme("error primary");
        dialog.addConfirmListener(event -> {
            try {
                User benutzer = pruefeAngezeigtenBenutzer();
                ermittleEigenesBuch(benutzer);
                tagebuchService.loescheEintrag(eintrag.getId(), benutzer.getId());
                formularZuruecksetzen();
                ladeInhalt();
                ReadlyUi.zeigeErfolg(Objects.equals(eintrag.getGeleseneSeiten(), 0)
                        ? "Notiz gelöscht." : "Leseeintrag gelöscht.");
            } catch (RuntimeException exception) {
                ReadlyUi.zeigeFehler(exception.getMessage());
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
        notiz.setInvalid(false);
        abbrechenButton.setVisible(false);
        aktualisiereFormularmodus();
    }

    // Erkennt reine Notizen auch nach einer späteren Änderung des Bibliotheksstatus.
    private boolean istReineNotiz() {
        return eintragInBearbeitung == null ? bereitsGelesen
                : Objects.equals(eintragInBearbeitung.getGeleseneSeiten(), 0);
    }

    // Blendet die Seiteneingabe bei Notizen aus und schützt historische Leseseiten.
    private void aktualisiereFormularmodus() {
        boolean reineNotiz = istReineNotiz();
        seiten.setVisible(!reineNotiz);
        seiten.setReadOnly(bereitsGelesen || reineNotiz);
        if (bereitsGelesen && eintragInBearbeitung != null && !reineNotiz) {
            seiten.setValue(eintragInBearbeitung.getGeleseneSeiten());
        }
        seiten.setRequiredIndicatorVisible(!reineNotiz && !bereitsGelesen);
        seiten.setInvalid(false);
        formularFelder.setColspan(datum, reineNotiz ? 2 : 1);
        notiz.setLabel(reineNotiz ? "Notiz" : "Notiz (optional)");
        notiz.setRequiredIndicatorVisible(reineNotiz);
        notiz.setInvalid(false);
        formularTitel.setText(reineNotiz
                ? (eintragInBearbeitung == null ? "Notiz hinzufügen" : "Notiz bearbeiten")
                : (eintragInBearbeitung == null ? "Leseeintrag hinzufügen" : "Leseeintrag bearbeiten"));
        speichernButton.setText(eintragInBearbeitung != null ? "Änderungen speichern"
                : reineNotiz ? "Notiz speichern" : "Eintrag speichern");
    }

    // Erstellt eine Karte für einen Statistikwert.
    private Div erstelleStatistikKarte(String bezeichnung, Span wert) {
        Div karte = ReadlyUi.erstelleKarte("tagebuch-buch-karte", true);
        Span label = new Span(bezeichnung);
        label.addClassName("tagebuch-buch-kennzahl-label");
        wert.addClassName("tagebuch-buch-kennzahl-wert");
        karte.add(label, wert);
        return karte;
    }
}
