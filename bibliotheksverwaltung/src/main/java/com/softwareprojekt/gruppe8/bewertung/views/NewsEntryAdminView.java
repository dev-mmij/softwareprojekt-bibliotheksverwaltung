package com.softwareprojekt.gruppe8.bewertung.views;

import com.softwareprojekt.gruppe8.bewertung.dto.NewsEntryDto;
import com.softwareprojekt.gruppe8.bewertung.service.NewsEntryService;
import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.security.access.AccessDeniedException;
import org.vaadin.lineawesome.LineAwesomeIconUrl;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Zeigt Administratoren die Verwaltung der Ankündigungen: Sie können Ankündigungen
 * erstellen, bearbeiten, löschen und in einer seitenweisen Übersicht ansehen.
 *
 * @author Moritz Rohla
 */

@Route(value = "admin/ankuendigungen", layout = MainLayout.class)
@PageTitle("Ankündigungen verwalten | Readly")
@Menu(title = "Ankündigungen", order = 910, icon = LineAwesomeIconUrl.NEWSPAPER)
@RolesAllowed("ADMIN")
@StyleSheet("styles/empfehlung/empfehlung.css")
public class NewsEntryAdminView extends VerticalLayout {

    private static final Logger LOG = LoggerFactory.getLogger(NewsEntryAdminView.class);
    private static final int SEITENGROESSE = 10;
    private static final DateTimeFormatter ZEITFORMAT = DateTimeFormatter
            .ofPattern("dd.MM.yyyy, HH:mm", Locale.GERMAN).withZone(ZoneId.of("Europe/Berlin"));

    private final NewsEntryService newsEntryService;
    private final TextField titel = new TextField("Titel");
    private final TextArea inhalt = new TextArea("Text");
    private final H3 formularTitel = new H3("Neue Ankündigung");
    private final Button speichern = new Button("Ankündigung erstellen");
    private final Button abbrechen = new Button("Bearbeiten abbrechen");
    private final Grid<NewsEntryDto> tabelle = new Grid<>(NewsEntryDto.class, false);
    private final Button zurueck = new Button("Zurück");
    private final Button weiter = new Button("Weiter");
    private final Span seitenInfo = new Span();
    private final Paragraph listenHinweis = new Paragraph();
    private NewsEntryDto bearbeiteterEintrag;
    private int aktuelleSeite = 0;

    public NewsEntryAdminView(NewsEntryService newsEntryService) {
        this.newsEntryService = newsEntryService;
        setWidthFull();
        setPadding(true);
        setSpacing(true);
        setAlignItems(Alignment.START);
        addClassName("empfehlung-view");
        getStyle().set("box-sizing", "border-box").set("min-width", "0")
                .set("max-width", "none").set("margin", "0");

        VerticalLayout inhaltsbereich = new VerticalLayout(erstelleFormular(), erstelleUebersicht());
        inhaltsbereich.setWidthFull();
        inhaltsbereich.setPadding(false);
        inhaltsbereich.setSpacing(true);
        inhaltsbereich.getStyle().set("max-width", "1100px").set("margin", "0 auto")
                .set("padding", "0 var(--lumo-space-m)")
                .set("box-sizing", "border-box").set("min-width", "0");

        add(erstelleKopfbereich(), inhaltsbereich);
        ladeSeite(0);
    }

    private Component erstelleKopfbereich() {
        H2 ueberschrift = new H2("Ankündigungen verwalten");
        ueberschrift.addClassName("seiten-titel");
        ueberschrift.getStyle().set("text-align", "left").set("align-self", "flex-start");
        Paragraph beschreibung = new Paragraph("Erstelle Mitteilungen für die Readly-Nutzer oder bearbeite bestehende Ankündigungen.");
        beschreibung.addClassName("seiten-beschreibung");
        beschreibung.getStyle().set("text-align", "left").set("align-self", "flex-start");
        VerticalLayout kopf = new VerticalLayout(ueberschrift, beschreibung);
        kopf.setPadding(false);
        kopf.setSpacing(false);
        kopf.setWidthFull();
        kopf.setAlignItems(Alignment.START);
        kopf.getStyle().set("text-align", "left").set("margin", "0")
                .set("max-width", "none").set("align-self", "flex-start");
        return kopf;
    }

    private Component erstelleFormular() {
        titel.setWidthFull();
        titel.setMaxLength(200);
        titel.setRequiredIndicatorVisible(true);
        titel.setHelperText("Maximal 200 Zeichen");
        titel.setErrorMessage("Bitte einen Titel mit höchstens 200 Zeichen eingeben.");
        inhalt.setWidthFull();
        inhalt.setMinHeight("180px");
        inhalt.setRequiredIndicatorVisible(true);
        inhalt.setErrorMessage("Bitte einen Ankündigungstext eingeben.");
        speichern.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        speichern.getStyle().set("background", "#7A2E3A");
        speichern.addClickListener(event -> speichereEintrag());
        abbrechen.setVisible(false);
        abbrechen.addClickListener(event -> formularZuruecksetzen());
        Div aktionen = new Div(speichern, abbrechen);
        aktionen.getStyle().set("display", "flex").set("flex-wrap", "wrap").set("gap", "10px");
        VerticalLayout formular = new VerticalLayout(formularTitel, titel, inhalt, aktionen);
        formular.setWidthFull();
        formular.getStyle().set("background", "var(--readly-flaeche, #FFFFFF)")
                .set("border", "1px solid var(--readly-rahmen, #D8D8D8)")
                .set("border-radius", "12px").set("box-sizing", "border-box");
        formularTitel.getStyle().set("margin", "0");
        return formular;
    }

    private Component erstelleUebersicht() {
        tabelle.setWidthFull();
        tabelle.setAllRowsVisible(true);
        tabelle.addColumn(NewsEntryDto::title).setHeader("Titel").setFlexGrow(1).setWidth("250px");
        tabelle.addColumn(NewsEntryDto::authorName).setHeader("Erstellt von").setAutoWidth(true);
        tabelle.addColumn(e -> ZEITFORMAT.format(e.updatedAt()))
                .setHeader("Zuletzt geändert (Berliner Zeit)").setAutoWidth(true);
        tabelle.addComponentColumn(eintrag -> {
            Button bearbeiten = new Button("Bearbeiten", event -> starteBearbeitung(eintrag));
            bearbeiten.getElement().setAttribute("aria-label", "Bearbeiten: " + eintrag.title());
            Button loeschen = new Button("Löschen", event -> bestaetigeLoeschen(eintrag));
            loeschen.addThemeVariants(ButtonVariant.LUMO_ERROR);
            loeschen.getElement().setAttribute("aria-label", "Löschen: " + eintrag.title());
            Div aktionen = new Div(bearbeiten, loeschen);
            aktionen.getStyle().set("display", "flex").set("gap", "8px");
            return aktionen;
        }).setHeader("Aktionen").setAutoWidth(true).setFlexGrow(0);
        zurueck.addClickListener(event -> ladeSeite(Math.max(0, aktuelleSeite - 1)));
        weiter.addClickListener(event -> ladeSeite(aktuelleSeite + 1));
        Button aktualisieren = new Button("Liste aktualisieren", event -> ladeSeite(0));
        seitenInfo.getElement().setAttribute("aria-live", "polite");
        listenHinweis.getElement().setAttribute("role", "status");
        listenHinweis.getStyle().set("color", "var(--readly-text-sekundaer)");
        Div navigation = new Div(zurueck, seitenInfo, weiter, aktualisieren);
        navigation.getStyle().set("display", "flex").set("align-items", "center")
                .set("flex-wrap", "wrap").set("gap", "12px");
        VerticalLayout uebersicht = new VerticalLayout(
                new H3("Vorhandene Ankündigungen"), listenHinweis, tabelle, navigation);
        uebersicht.setPadding(false);
        uebersicht.setWidthFull();
        return uebersicht;
    }
    private void speichereEintrag() {
        boolean titelUngueltig = titel.getValue().isBlank() || titel.getValue().length() > 200;
        boolean textUngueltig = inhalt.getValue().isBlank();
        titel.setInvalid(titelUngueltig);
        inhalt.setInvalid(textUngueltig);
        if (titelUngueltig || textUngueltig) {
            return;
        }

        boolean neu = bearbeiteterEintrag == null;
        speichern.setEnabled(false);
        try {
            if (neu) {
                newsEntryService.createNewsEntry(titel.getValue(), inhalt.getValue());
            } else {
                newsEntryService.updateNewsEntry(bearbeiteterEintrag.id(), bearbeiteterEintrag.version(),
                        titel.getValue(), inhalt.getValue());
            }
        } catch (RuntimeException exception) {
            zeigeFehler(exception);
            return;
        } finally {
            speichern.setEnabled(true);
        }
        formularZuruecksetzen();
        Notification.show(neu ? "Ankündigung erstellt." : "Änderungen gespeichert.");
        ladeSeite(neu ? 0 : aktuelleSeite);
    }

    private void starteBearbeitung(NewsEntryDto eintrag) {
        if (hatUngespeicherteEingaben()) {
            ConfirmDialog dialog = new ConfirmDialog();
            dialog.setHeader("Ungespeicherte Eingaben verwerfen?");
            dialog.setText("Beim Öffnen der Ankündigung werden deine aktuellen Formulareingaben ersetzt.");
            dialog.setCancelable(true);
            dialog.setCancelText("Abbrechen");
            dialog.setConfirmText("Verwerfen und öffnen");
            dialog.addConfirmListener(event -> ladeFormular(eintrag));
            dialog.open();
        } else {
            ladeFormular(eintrag);
        }
    }

    private boolean hatUngespeicherteEingaben() {
        if (bearbeiteterEintrag == null) {
            return !titel.getValue().isEmpty() || !inhalt.getValue().isEmpty();
        }
        return !titel.getValue().equals(bearbeiteterEintrag.title())
                || !inhalt.getValue().equals(bearbeiteterEintrag.text());
    }

    private void ladeFormular(NewsEntryDto eintrag) {
        bearbeiteterEintrag = eintrag;
        titel.setValue(eintrag.title());
        inhalt.setValue(eintrag.text());
        titel.setInvalid(false);
        inhalt.setInvalid(false);
        formularTitel.setText("Ankündigung bearbeiten");
        speichern.setText("Änderungen speichern");
        abbrechen.setVisible(true);
        titel.focus();
    }

    private void formularZuruecksetzen() {
        bearbeiteterEintrag = null;
        titel.clear();
        inhalt.clear();
        titel.setInvalid(false);
        inhalt.setInvalid(false);
        formularTitel.setText("Neue Ankündigung");
        speichern.setText("Ankündigung erstellen");
        abbrechen.setVisible(false);
    }
    private void bestaetigeLoeschen(NewsEntryDto eintrag) {
        ConfirmDialog dialog = new ConfirmDialog();
        dialog.setHeader("Ankündigung löschen?");
        dialog.setText("„" + eintrag.title() + "“ wird dauerhaft gelöscht. "
                + "Das kann nicht rückgängig gemacht werden.");
        dialog.setCancelable(true);
        dialog.setCancelText("Abbrechen");
        dialog.setConfirmText("Löschen");
        dialog.setConfirmButtonTheme("error primary");
        dialog.addConfirmListener(event -> {
            try {
                newsEntryService.deleteNewsEntry(eintrag.id(), eintrag.version());
            } catch (RuntimeException exception) {
                zeigeFehler(exception);
                return;
            }
            if (bearbeiteterEintrag != null && bearbeiteterEintrag.id().equals(eintrag.id())) {
                formularZuruecksetzen();
            }
            Notification.show("Ankündigung gelöscht.");
            ladeSeite(aktuelleSeite);
        });
        dialog.open();
    }

    private void ladeSeite(int seite) {
        try {
            Page<NewsEntryDto> ergebnis = newsEntryService.getNewsEntries(seite, SEITENGROESSE);
            if (ergebnis.getTotalPages() > 0 && seite >= ergebnis.getTotalPages()) {
                ergebnis = newsEntryService.getNewsEntries(ergebnis.getTotalPages() - 1, SEITENGROESSE);
            }
            tabelle.setItems(ergebnis.getContent());
            aktuelleSeite = ergebnis.getTotalElements() == 0 ? 0 : ergebnis.getNumber();
            zurueck.setEnabled(aktuelleSeite > 0);
            weiter.setEnabled(ergebnis.hasNext());
            seitenInfo.setText(ergebnis.getTotalPages() == 0 ? "Keine Einträge"
                    : "Seite " + (aktuelleSeite + 1) + " von " + ergebnis.getTotalPages());
            listenHinweis.setText(ergebnis.isEmpty() ? "Noch keine Ankündigungen auf dieser Seite vorhanden." : "");
            listenHinweis.setVisible(ergebnis.isEmpty());
        } catch (RuntimeException exception) {
            tabelle.setItems(List.<NewsEntryDto>of());
            zurueck.setEnabled(false);
            weiter.setEnabled(false);
            seitenInfo.setText("Laden fehlgeschlagen");
            listenHinweis.setText("Die Übersicht konnte nicht geladen werden. Versuche es über Liste aktualisieren erneut.");
            listenHinweis.setVisible(true);
            zeigeFehler(exception);
        }
    }
    private void zeigeFehler(RuntimeException exception) {
        String meldung;
        if (exception instanceof AccessDeniedException) {
            meldung = "Für diese Aktion ist eine aktuelle Admin-Anmeldung erforderlich.";
        } else if (exception instanceof OptimisticLockingFailureException) {
            meldung = "Die Ankündigung wurde inzwischen geändert oder gelöscht. "
                    + "Deine Formulareingaben bleiben erhalten. Kopiere sie bei Bedarf, "
                    + "aktualisiere die Liste und öffne den aktuellen Eintrag erneut.";
        } else if (exception instanceof IllegalArgumentException) {
            meldung = exception.getMessage();
        } else {
            LOG.error("Fehler in der Ankündigungsverwaltung", exception);
            meldung = "Die Aktion konnte nicht abgeschlossen werden. "
                    + "Bitte prüfe vor einem erneuten Versuch den Stand über Liste aktualisieren.";
        }
        Notification notification = Notification.show(meldung, 8000, Notification.Position.MIDDLE);
        notification.addThemeVariants(NotificationVariant.LUMO_ERROR);
    }
}