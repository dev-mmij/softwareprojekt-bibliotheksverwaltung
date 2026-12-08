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
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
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
    private static final int MAXIMALE_ANZEIGE = 50;
    private static final DateTimeFormatter ZEITFORMAT = DateTimeFormatter
            .ofPattern("dd.MM.yyyy, HH:mm", Locale.GERMAN).withZone(ZoneId.of("Europe/Berlin"));

    private final NewsEntryService newsEntryService;
    private final TextField titel = new TextField("Titel");
    private final TextArea inhalt = new TextArea("Text");
    private final H3 formularTitel = new H3("Neue Ankündigung");
    private final Button speichern = new Button("Ankündigung erstellen");
    private final Button abbrechen = new Button("Bearbeiten abbrechen");
    private final Grid<NewsEntryDto> tabelle = new Grid<>(NewsEntryDto.class, false);
    private final Paragraph listenHinweis = new Paragraph();
    private NewsEntryDto bearbeiteterEintrag;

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
        inhaltsbereich.getStyle().set("max-width", "1100px").set("margin", "0 auto")
                .set("padding", "0 var(--lumo-space-m)")
                .set("box-sizing", "border-box").set("min-width", "0");
        inhaltsbereich.setWidthFull();
        inhaltsbereich.setPadding(false);

        add(new Seitenkopf("Ankündigungen verwalten",
                        "Erstelle Mitteilungen für die Readly-Nutzer oder bearbeite bestehende Ankündigungen."),
                inhaltsbereich);
        ladeEintraege();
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
        formularTitel.getStyle().set("margin", "0");
        VerticalLayout formular = new VerticalLayout(formularTitel, titel, inhalt, aktionen);
        formular.setWidthFull();
        formular.getStyle().set("background", "var(--readly-flaeche, #FFFFFF)")
                .set("border", "1px solid var(--readly-rahmen, #D8D8D8)")
                .set("border-radius", "12px").set("box-sizing", "border-box");
        return formular;
    }

    private Component erstelleUebersicht() {
        tabelle.setWidthFull();
        tabelle.setAllRowsVisible(true);
        tabelle.getStyle().set("border", "1px solid var(--readly-rahmen, #D8D8D8)")
                .set("border-radius", "12px").set("overflow", "hidden")
                .set("background", "#FFFFFF").set("--lumo-base-color", "#FFFFFF");
        tabelle.addColumn(NewsEntryDto::title).setHeader("Titel").setFlexGrow(1).setWidth("250px");
        tabelle.addColumn(NewsEntryDto::authorName).setHeader("Erstellt von").setAutoWidth(true);
        tabelle.addColumn(e -> ZEITFORMAT.format(e.updatedAt()))
                .setHeader("Zuletzt geändert").setAutoWidth(true);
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
        listenHinweis.getElement().setAttribute("role", "status");
        listenHinweis.getStyle().set("color", "var(--readly-text-sekundaer)");
        VerticalLayout uebersicht = new VerticalLayout(
                new H3("Vorhandene Ankündigungen"), listenHinweis, tabelle);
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
        ladeEintraege();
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
            ladeEintraege();
        });
        dialog.open();
    }

    private void ladeEintraege() {
        try {
            Page<NewsEntryDto> ergebnis = newsEntryService.getNewsEntries(0, MAXIMALE_ANZEIGE);
            tabelle.setItems(ergebnis.getContent());
            if (ergebnis.isEmpty()) {
                listenHinweis.setText("Noch keine Ankündigungen vorhanden.");
            } else if (ergebnis.hasNext()) {
                listenHinweis.setText("Es werden die neuesten " + MAXIMALE_ANZEIGE + " von "
                        + ergebnis.getTotalElements() + " Ankündigungen angezeigt.");
            }
            listenHinweis.setVisible(ergebnis.isEmpty() || ergebnis.hasNext());
        } catch (RuntimeException exception) {
            tabelle.setItems(List.<NewsEntryDto>of());
            listenHinweis.setText("Die Übersicht konnte nicht geladen werden. Lade die Seite neu und versuche es erneut.");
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
                    + "lade die Seite neu und öffne den aktuellen Eintrag erneut.";
        } else if (exception instanceof IllegalArgumentException) {
            meldung = exception.getMessage();
        } else {
            LOG.error("Fehler in der Ankündigungsverwaltung", exception);
            meldung = "Die Aktion konnte nicht abgeschlossen werden. "
                    + "Bitte lade die Seite neu und prüfe den Stand, bevor du es erneut versuchst.";
        }
        Notification notification = Notification.show(meldung, 8000, Notification.Position.MIDDLE);
        notification.addThemeVariants(NotificationVariant.LUMO_ERROR);
    }
}