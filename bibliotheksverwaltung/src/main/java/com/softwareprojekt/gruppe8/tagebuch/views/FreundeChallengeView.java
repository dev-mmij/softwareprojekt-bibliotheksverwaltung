//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.views;

import com.softwareprojekt.gruppe8.common.views.ReadlySeitennavigation;
import com.softwareprojekt.gruppe8.tagebuch.domain.FreundeChallengeTyp;
import com.softwareprojekt.gruppe8.tagebuch.domain.FreundeTeilnahmeStatus;
import com.softwareprojekt.gruppe8.tagebuch.service.FreundeChallengeService;
import com.softwareprojekt.gruppe8.tagebuch.service.ChallengeHinweisService;
import com.softwareprojekt.gruppe8.tagebuch.service.FreundeChallengeService.*;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.combobox.MultiSelectComboBox;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

// Eingebettete Ansicht ohne eigene Route; die Hauptnavigation bleibt in ChallengeView.
@StyleSheet("context://styles/tagebuch/tagebuch-common.css")
@StyleSheet("context://styles/tagebuch/challenge.css")
@StyleSheet("context://styles/tagebuch/freunde-challenge.css")
public class FreundeChallengeView extends VerticalLayout {
    private static final DateTimeFormatter DATUM = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private final FreundeChallengeService service;
    private final ChallengeHinweisService hinweisService;
    private final Runnable neuLaden;
    private Tab einladungenTab;
    private int modus;
    private int seite;
    private Dialog offenerDialog;
    private ConfirmDialog bestaetigung;

    public FreundeChallengeView(FreundeChallengeService service, ChallengeHinweisService hinweisService, Runnable neuLaden) {
        this.service = service;
        this.hinweisService = hinweisService;
        this.neuLaden = neuLaden;
        setWidthFull();
        setPadding(false);
        setSpacing(true);
        addClassName("freunde-challenge-view");
    }

    // Entfernt Daten und Dialoge bei Navigation oder Benutzerwechsel.
    void leeren() {
        if (offenerDialog != null) { offenerDialog.close(); offenerDialog = null; }
        if (bestaetigung != null) { bestaetigung.close(); bestaetigung = null; }
        removeAll();
        einladungenTab = null;
    }

    void zuruecksetzen() { modus = 0; seite = 0; leeren(); }

    // Lädt nur die ausgewählte Seite der privaten Challenges.
    void laden(Long id) {
        leeren();
        H3 titel = new H3("Freunde-Challenges");
        titel.addClassName("freunde-challenge-titel");
        Paragraph text = new Paragraph("Lies gemeinsam mit deinen Freunden und verfolge eure Leseziele.");
        text.addClassName("freunde-challenge-text");
        Button erstellen = new Button("Challenge erstellen", VaadinIcon.PLUS.create(), e -> aktion(() -> oeffneFormular(id)));
        erstellen.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        erstellen.addClassName("freunde-challenge-erstellen");
        HorizontalLayout kopf = new HorizontalLayout(titel, erstellen);
        kopf.setWidthFull(); kopf.setAlignItems(Alignment.CENTER); kopf.setJustifyContentMode(JustifyContentMode.BETWEEN);
        kopf.addClassName("freunde-challenge-kopf");
        einladungenTab = new Tab("Einladungen");
        Tabs tabs = new Tabs(new Tab("Aktiv"), einladungenTab, new Tab("Abgeschlossen"));
        tabs.setSelectedIndex(modus);
        tabs.addSelectedChangeListener(e -> { modus = tabs.getSelectedIndex(); seite = 0; neuLaden.run(); });
        add(kopf, text, ReadlyUi.erstelleWerkzeugleiste(tabs, neuLaden));
        try {
            var daten = service.findeSeite(id, modus, seite);
            if (seite > 0 && seite >= daten.getTotalPages()) {
                seite = Math.max(0, daten.getTotalPages() - 1);
                daten = service.findeSeite(id, modus, seite);
            }
            for (Anzeige a : daten.getContent()) add(erstelleKarte(id, a));
            // Nur Einladungen auf der geöffneten Seite werden als gesehen markiert.
            if (modus == 1 && !daten.isEmpty()) {
                try {
                    hinweisService.freundeGesehen(id, daten.getContent().stream().map(Anzeige::id).toList());
                } catch (RuntimeException e) {
                    ReadlyUi.zeigeFehler("Lesestatus konnte nicht gespeichert werden.");
                }
            }
            if (daten.isEmpty()) add(new Paragraph(switch (modus) {
                case 1 -> "Du hast keine offenen Einladungen.";
                case 2 -> "Noch keine abgeschlossenen Freunde-Challenges.";
                default -> "Du hast noch keine aktiven Freunde-Challenges.";
            }));
            if (daten.getTotalPages() > 0) {
                add(ReadlySeitennavigation.erstelle(seite, daten.getTotalPages(), zielseite -> {
                    seite = zielseite;
                    neuLaden.run();
                }));
            }
        } catch (RuntimeException e) { ReadlyUi.zeigeFehler("Freunde-Challenges konnten nicht geladen werden: " + e.getMessage()); }
    }

    // Zeigt noch ungesehene Einladungen getrennt von bereits gelesenen offenen Einladungen.
    void zeigeEinladungsHinweis(long anzahl) {
        if (einladungenTab != null) einladungenTab.setLabel("Einladungen" + (anzahl > 0 ? " (" + anzahl + ")" : ""));
    }

    // Zeigt eine Challenge mit eigenem Fortschritt; Freundesdaten bleiben im Teilnehmerdialog.
    private Div erstelleKarte(Long id, Anzeige a) {
        Div karte = ReadlyUi.erstelleKarte("challenge-karte", true);
        H3 titel = new H3(a.titel());
        titel.addClassName("freunde-challenge-kartentitel");
        String ziel = switch (a.typ()) {
            case BUCH -> "Buch: " + a.buchTitel();
            case SEITEN -> a.ziel() + " Seiten lesen";
            case BUECHER -> a.ziel() + " Bücher lesen";
        };
        LocalDate heute = LocalDate.now();
        boolean offen = !a.beendet() && !a.ende().isBefore(heute);
        String status = a.beendet() ? "Vorzeitig beendet" : a.status() == FreundeTeilnahmeStatus.ABGELEHNT ? "Einladung abgelehnt"
                : a.status() == FreundeTeilnahmeStatus.AUSGETRETEN ? "Teilnahme beendet"
                : !offen ? "Zeitraum beendet" : a.status() == FreundeTeilnahmeStatus.EINGELADEN ? "Einladung offen"
                : a.start().isAfter(heute) ? "Startet am " + a.start().format(DATUM) : "Aktiv";
        Span statusText = new Span(status + (a.ersteller() ? " · Von dir erstellt" : ""));
        statusText.addClassName("freunde-challenge-status-text");
        karte.add(titel, statusText, new Paragraph(ziel), new Paragraph(a.start().format(DATUM) + " – " + a.ende().format(DATUM)));
        if (!a.beschreibung().isBlank()) karte.add(new Paragraph(a.beschreibung()));
        if (offen && a.status() == FreundeTeilnahmeStatus.ANGENOMMEN && a.eigenerFortschritt() != null) {
            karte.add(erstelleFortschrittsbereich(a, a.eigenerFortschritt(), "Dein Fortschritt"));
        }
        HorizontalLayout buttons = new HorizontalLayout(); buttons.addClassName("freunde-challenge-aktionen");
        if (offen && a.status() == FreundeTeilnahmeStatus.EINGELADEN) {
            Button annehmen = new Button("Annehmen", e -> aktion(() -> { service.antworten(id, a.id(), true); modus = 0; seite = 0; neuLaden.run(); }));
            annehmen.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            buttons.add(annehmen, new Button("Ablehnen", e -> aktion(() -> { service.antworten(id, a.id(), false); neuLaden.run(); })));
        }
        if (a.status() == FreundeTeilnahmeStatus.ANGENOMMEN) {
            buttons.add(new Button("Challenge ansehen", VaadinIcon.USERS.create(), e -> aktion(() -> oeffneDetails(id, a))));
            if (offen) {
                String label = a.ersteller() ? "Challenge beenden" : "Teilnahme beenden";
                buttons.add(new Button(label, e -> bestaetige(label, () -> {
                    if (a.ersteller()) service.beenden(id, a.id()); else service.austreten(id, a.id());
                    neuLaden.run();
                })));
            }
        }
        karte.add(buttons); return karte;
    }

    // Zeigt nur den freigegebenen aggregierten Fortschritt bestätigter Teilnehmer.
    private void oeffneDetails(Long id, Anzeige a) {
        List<Fortschritt> daten = service.findeFortschritt(id, a.id());
        Dialog dialog = neuerDialog(a.titel());
        dialog.addClassName("freunde-challenge-teilnehmerdialog");
        // Die Dialogbreite wird auch über die Vaadin-API an das Overlay übergeben.
        dialog.setWidth("min(900px, calc(100vw - 32px))");
        VerticalLayout inhalt = new VerticalLayout(); inhalt.setPadding(false); inhalt.setWidthFull();
        inhalt.addClassName("freunde-challenge-teilnehmerinhalt");
        inhalt.add(new Paragraph(a.start().format(DATUM) + " – " + a.ende().format(DATUM)), new H3("Fortschritt der Teilnehmer (" + daten.size() + ")"));
        for (Fortschritt f : daten) {
            Div karte = ReadlyUi.erstelleKarte("challenge-karte", true);
            karte.add(erstelleFortschrittsbereich(a, f, f.name()));
            inhalt.add(karte);
        }
        dialog.add(inhalt); dialog.getFooter().add(new Button("Schließen", e -> dialog.close())); dialog.open();
    }

    // Verwendet dieselbe Fortschrittsanzeige für die eigene Karte und alle Freunde.
    private Div erstelleFortschrittsbereich(Anzeige a, Fortschritt f, String titel) {
        Span name = new Span(titel);
        name.addClassName("freunde-challenge-teilnehmername");
        Span prozent = new Span(f.prozent() + " %");
        prozent.addClassName("freunde-challenge-fortschrittswert");
        prozent.setClassName("freunde-challenge-ziel-erreicht", f.zielErreicht());
        HorizontalLayout kopf = new HorizontalLayout(name, prozent);
        kopf.setWidthFull(); kopf.setAlignItems(Alignment.CENTER);
        kopf.addClassName("freunde-challenge-fortschrittskopf");
        Div fuellung = new Div();
        fuellung.addClassName("freunde-challenge-fortschrittsfuellung");
        fuellung.setClassName("freunde-challenge-ziel-erreicht", f.zielErreicht());
        fuellung.getElement().getStyle().set("--tagebuch-fortschritt", f.prozent() + "%");
        Div balken = new Div(fuellung);
        balken.addClassName("freunde-challenge-fortschrittsbalken");
        balken.getElement().setAttribute("role", "progressbar");
        balken.getElement().setAttribute("aria-label", titel);
        balken.getElement().setAttribute("aria-valuemin", "0");
        balken.getElement().setAttribute("aria-valuemax", "100");
        balken.getElement().setAttribute("aria-valuenow", String.valueOf(f.prozent()));
        String stand = switch (a.typ()) {
            case SEITEN -> f.wert() + " / " + a.ziel() + " Seiten gelesen";
            case BUECHER -> f.wert() + " / " + a.ziel() + " Bücher gelesen";
            case BUCH -> f.wert() + " / " + a.ziel() + " Buch abgeschlossen";
        };
        Span zielstand = new Span(stand);
        zielstand.addClassName("freunde-challenge-zielstand");
        Div bereich = new Div(kopf, balken, zielstand);
        if (a.typ() == FreundeChallengeTyp.BUCH) {
            String seitenText = f.buchseiten() + " Seiten gelesen";
            if (f.buchSeitenzahl() != null) {
                seitenText = f.buchseiten() + " / " + f.buchSeitenzahl() + " Seiten gelesen";
            }
            // Keine erfundenen Leseseiten bei einem Abschluss ohne Tagebucheinträge.
            if (f.zielErreicht() && f.buchseiten() == 0) {
                seitenText = "Buch gelesen · keine Seitenangabe für den Teilnahmezeitraum";
            }
            Span seiten = new Span(seitenText);
            seiten.addClassName("freunde-challenge-seiten");
            bereich.add(seiten);
            if (!f.zielErreicht() && f.buchSeitenzahl() == null) {
                Span hinweis = new Span("Seitenzahl des Buches unbekannt");
                hinweis.addClassName("freunde-challenge-hinweis");
                bereich.add(hinweis);
            }
        }
        LocalDate heute = LocalDate.now();
        String statusText = f.zielErreicht() ? "Ziel erreicht" : a.beendet() ? "Challenge beendet"
                : a.ende().isBefore(heute) ? "Ziel nicht erreicht"
                : a.start().isAfter(heute) ? "Challenge noch nicht gestartet" : "Ziel noch offen";
        HorizontalLayout status = new HorizontalLayout();
        status.setAlignItems(Alignment.CENTER);
        status.addClassName("freunde-challenge-zielstatus");
        if (f.zielErreicht()) {
            var icon = VaadinIcon.CHECK_CIRCLE.create();
            icon.setSize("16px"); icon.getElement().setAttribute("aria-hidden", "true");
            status.add(icon);
            status.addClassName("freunde-challenge-zielstatus-erreicht");
        } else {
            status.addClassName("freunde-challenge-zielstatus-offen");
        }
        status.add(new Span(statusText));
        bereich.add(status);
        bereich.addClassName("freunde-challenge-fortschrittsbereich");
        return bereich;
    }

    // Erstellt das Formular für Titel, Ziel, Zeitraum und bestätigte Freunde.
    private void oeffneFormular(Long id) {
        List<Freund> freunde = service.findeFreunde(id);
        if (freunde.isEmpty()) { ReadlyUi.zeigeFehler("Du brauchst mindestens einen bestätigten Freund."); return; }
        Dialog dialog = neuerDialog("Neue Freunde-Challenge");
        TextField titel = new TextField("Titel"); titel.setMaxLength(120); titel.setRequiredIndicatorVisible(true);
        TextArea beschreibung = new TextArea("Beschreibung (optional)"); beschreibung.setMaxLength(1000);
        Select<FreundeChallengeTyp> typ = new Select<>(); typ.setLabel("Challenge-Typ");
        typ.setItems(FreundeChallengeTyp.values()); typ.setItemLabelGenerator(FreundeChallengeTyp::getLabel); typ.setValue(FreundeChallengeTyp.SEITEN);
        IntegerField ziel = new IntegerField("Zielwert (Seiten)"); ziel.setMin(1); ziel.setMax(100000); ziel.setValue(1000);
        TextField suche = new TextField("Buch suchen (Titel oder ISBN)"); suche.setMaxLength(120);
        ComboBox<BuchAuswahl> buch = new ComboBox<>("Buch auswählen"); buch.setItemLabelGenerator(b -> b.titel() + (b.isbn() == null ? "" : " · " + b.isbn()));
        Button suchen = new Button("Suchen", VaadinIcon.SEARCH.create(), e -> aktion(() -> {
            buch.clear(); var treffer = service.sucheBuecher(id, suche.getValue()); buch.setItems(treffer);
            if (treffer.isEmpty()) Notification.show("Keine Treffer. Bitte mindestens zwei Zeichen eingeben.");
            else if (treffer.size() == 1) buch.setValue(treffer.get(0));
        }));
        HorizontalLayout suchleiste = new HorizontalLayout(suche, suchen); suchleiste.setWidthFull(); suchleiste.setAlignItems(Alignment.END); suche.setWidthFull();
        suchleiste.addClassName("freunde-challenge-suchleiste");
        suchleiste.setVisible(false); buch.setVisible(false);
        typ.addValueChangeListener(e -> {
            boolean buchziel = e.getValue() == FreundeChallengeTyp.BUCH;
            buch.setVisible(buchziel); suchleiste.setVisible(buchziel); ziel.setVisible(!buchziel);
            if (e.getValue() == FreundeChallengeTyp.SEITEN) { ziel.setLabel("Zielwert (Seiten)"); ziel.setMax(100000); ziel.setValue(1000); }
            else if (e.getValue() == FreundeChallengeTyp.BUECHER) { ziel.setLabel("Zielwert (Bücher)"); ziel.setMax(1000); ziel.setValue(3); }
        });
        DatePicker start = datum("Startdatum"), ende = datum("Enddatum");
        start.setMin(LocalDate.now()); start.setValue(LocalDate.now()); ende.setMin(start.getValue()); ende.setValue(LocalDate.now().plusDays(14));
        start.addValueChangeListener(e -> { if (e.getValue() != null) { ende.setMin(e.getValue()); if (ende.getValue() == null || ende.getValue().isBefore(e.getValue())) ende.setValue(e.getValue()); } });
        MultiSelectComboBox<Freund> auswahl = new MultiSelectComboBox<>("Freunde einladen (1–9)");
        auswahl.setItems(freunde); auswahl.setItemLabelGenerator(Freund::name);
        FormLayout form = new FormLayout(); form.setWidthFull();
        form.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1), new FormLayout.ResponsiveStep("500px", 2));
        form.add(titel, typ, beschreibung, ziel, suchleiste, buch, start, ende, auswahl);
        form.setColspan(beschreibung, 2); form.setColspan(suchleiste, 2); form.setColspan(buch, 2); form.setColspan(auswahl, 2);
        dialog.add(form, new Paragraph("Die Teilnahme beginnt frühestens am Tag der Annahme. Der Fortschritt wird aus Lesetagebuch und Bibliothek berechnet."));
        Button speichern = new Button("Challenge erstellen", e -> aktion(() -> {
            service.erstellen(id, titel.getValue(), beschreibung.getValue(), typ.getValue(), buch.getValue() == null ? null : buch.getValue().id(),
                    ziel.getValue(), start.getValue(), ende.getValue(), auswahl.getValue().stream().map(Freund::id).collect(Collectors.toSet()));
            dialog.close(); modus = 0; seite = 0; neuLaden.run();
            ReadlyUi.zeigeErfolg("Challenge erstellt und Einladungen gesendet.");
        }));
        speichern.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        dialog.getFooter().add(new Button("Abbrechen", e -> dialog.close()), speichern); dialog.open();
    }

    // Verwendet dieselbe deutsche Kalenderdarstellung wie die Administration.
    private DatePicker datum(String label) {
        DatePicker picker = new DatePicker(label); picker.setLocale(Locale.GERMANY);
        picker.setI18n(new DatePicker.DatePickerI18n().setFirstDayOfWeek(1).setDateFormat("dd.MM.yyyy")
                .setMonthNames(List.of("Januar", "Februar", "März", "April", "Mai", "Juni", "Juli", "August", "September", "Oktober", "November", "Dezember"))
                .setWeekdays(List.of("Sonntag", "Montag", "Dienstag", "Mittwoch", "Donnerstag", "Freitag", "Samstag"))
                .setWeekdaysShort(List.of("So", "Mo", "Di", "Mi", "Do", "Fr", "Sa")).setToday("Heute").setCancel("Abbrechen"));
        return picker;
    }

    // Öffnet Dialoge innerhalb der Hauptansicht und hält nur einen Dialog aktiv.
    private Dialog neuerDialog(String titel) {
        if (offenerDialog != null) offenerDialog.close();
        Dialog dialog = new Dialog(); dialog.setHeaderTitle(titel); dialog.addClassName("freunde-challenge-dialog");
        offenerDialog = dialog; return dialog;
    }

    private void bestaetige(String titel, Runnable ausfuehren) {
        if (bestaetigung != null) bestaetigung.close();
        ConfirmDialog dialog = new ConfirmDialog(); dialog.setHeader(titel + "?");
        dialog.setText("Die bisherige Lesehistorie bleibt erhalten."); dialog.setCancelable(true);
        dialog.setCancelText("Abbrechen"); dialog.setConfirmText("Beenden");
        dialog.addConfirmListener(e -> aktion(ausfuehren)); bestaetigung = dialog; dialog.open();
    }

    // Zeigt Fehler an, ohne die Eingaben des Benutzers zu verwerfen.
    private void aktion(Runnable ausfuehren) {
        try { ausfuehren.run(); } catch (RuntimeException e) { ReadlyUi.zeigeFehler(e.getMessage()); }
    }
}
