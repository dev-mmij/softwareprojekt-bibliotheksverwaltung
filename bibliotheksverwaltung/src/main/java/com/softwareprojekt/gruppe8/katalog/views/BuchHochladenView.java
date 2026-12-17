package com.softwareprojekt.gruppe8.katalog.views;

import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.service.BuchService;
import com.softwareprojekt.gruppe8.katalog.util.BuchUploadValidator;
import com.softwareprojekt.gruppe8.katalog.views.components.buchhochladen.BuchAngabenCard;
import com.softwareprojekt.gruppe8.katalog.views.components.buchhochladen.BuchCoverCard;
import com.softwareprojekt.gruppe8.katalog.views.components.buchhochladen.BuchHochladenCard;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;

import java.util.List;

/**
 * View zum Hochladen und Veröffentlichen eines neuen Buches
 * Nur für Nutzerinnen und Nutzer mit der Rolle AUTHOR oder ADMIN zugänglich.
 * Kombiniert BuchAngabenCard, BuchCoverCard und BuchHochladenCard
 * inklusive Validierung über BuchUploadValidator
 * 
 * @author Marco Mijatovic
 */
@Route(value = "buch-hochladen", layout = MainLayout.class)
@PageTitle("Buch hochladen | Readly")
@StyleSheet("styles/katalog/buch-erstellen.css")
@RolesAllowed({"AUTHOR", "ADMIN"})
public class BuchHochladenView extends Div {

    private final BuchService buchService;
    private final BuchUploadValidator validator = new BuchUploadValidator();

    private final BuchAngabenCard angabenCard;
    private final BuchCoverCard coverCard;
    private final BuchHochladenCard buchHochladenCard;
    private final Checkbox rechteCheckbox = new Checkbox("Ich bin zur Veröffentlichung berechtigt und besitze die nötigen Rechte an Text und Cover.");
    private final Span footerHint = new Span();
    private final Button publishButton = new Button("Buch veröffentlichen");

    /**
     * Erstellt die Upload-View, lädt verfügbare Autoren und Genres aus dem BuchService,
     * baut das zweispaltige Formular-Layout auf und führt die initiale Validierung aus.
     */
    public BuchHochladenView(BuchService buchService) {
        this.buchService = buchService;

        addClassName("buch-hochladen-view");

        List<String> autorenNamen = buchService.getAlleAutorenNamen();
        List<String> genreNamen = buchService.getAlleGenreBezeichnungen();

        this.angabenCard = new BuchAngabenCard(autorenNamen, genreNamen, this::updateFormState);
        this.coverCard = new BuchCoverCard();
        this.buchHochladenCard = new BuchHochladenCard(this::updateFormState);

        Div container = new Div(
                createHeader(),
                createMainGrid(),
                createFooter()
        );
        container.addClassName("buch-hochladen-container");

        add(container);
        updateFormState();
    }

    // Erstellt den Kopfbereich mit Seitentitel, Untertitel und Status-Badge
    private Div createHeader() {
        H1 title = new H1("Buch hochladen");
        title.addClassName("buch-hochladen-title");

        Paragraph subtitle = new Paragraph("Bringe deine nächste Geschichte in die Readly-Bibliothek.");
        subtitle.addClassName("buch-hochladen-subtitle");

        Div titleGroup = new Div(title, subtitle);

        Span badge = new Span("Neu · Noch nicht veröffentlicht");
        badge.addClassName("buch-hochladen-status-badge");

        Div header = new Div(titleGroup, badge);
        header.addClassName("buch-hochladen-header");
        return header;
    }

    /**
     * Erstellt das zweispaltige Haupt-Grid: links die Buchangaben und die Rechte-Bestätigung,
     * rechts die Cover-Vorschau und der Datei-Upload.
     */
    private Div createMainGrid() {
        Div rightsCard = new Div();
        rightsCard.addClassName("readly-upload-card");
        rechteCheckbox.addValueChangeListener(e -> updateFormState());

        Paragraph rightsHint = new Paragraph(
                "Nach dem Veröffentlichen erscheint dein Buch im Katalog und auf deiner Autorenseite."
        );
        rightsHint.addClassName("rights-checkbox-hint");
        rightsCard.add(rechteCheckbox, rightsHint);

        Div leftCol = new Div(angabenCard, rightsCard);
        leftCol.addClassName("buch-hochladen-left-col");

        Div rightCol = new Div(coverCard, buchHochladenCard);
        rightCol.addClassName("buch-hochladen-right-col");

        Div grid = new Div(leftCol, rightCol);
        grid.addClassName("buch-hochladen-grid");
        return grid;
    }

    /**
     * Erstellt den Footer-Bereich mit Validierungshinweis und dem (initial deaktivierten)
     * „Buch veröffentlichen“-Button.
     */
    private Div createFooter() {
        footerHint.addClassName("footer-validation-hint");

        publishButton.addClassName("publish-button");
        publishButton.setEnabled(false);
        publishButton.addClickListener(e -> handlePublish());

        Div footer = new Div(footerHint, publishButton);
        footer.addClassName("buch-hochladen-footer");
        return footer;
    }

    /**
     * Aktualisiert bei jeder Formularänderung die Live-Vorschau in der BuchCoverCard
     * und prüft über den BuchUploadValidator, ob das Buch veröffentlicht werden darf.
     */
    private void updateFormState() {
        coverCard.updateCover(
                angabenCard.getTitel(),
                angabenCard.getAutor(),
                angabenCard.getGenre(),
                angabenCard.getIsbn()
        );

        BuchUploadValidator.ValidationResult result = validator.validate(
                angabenCard,
                buchHochladenCard,
                Boolean.TRUE.equals(rechteCheckbox.getValue())
        );

        footerHint.setText(result.statusMessage());
        publishButton.setEnabled(result.valid());
    }

    /**
     * Speichert das neue Buch, zeigt eine Erfolgsmeldung
     * und navigiert anschließend direkt zur BuchDetailsView des veröffentlichten Buches
     */
    private void handlePublish() {
        Buch gespeichert = buchService.veroeffentlicheBuch(
                angabenCard.getTitel(),
                angabenCard.getAutor(),
                angabenCard.getGenre(),
                angabenCard.getKlappentext(),
                angabenCard.getSprache(),
                angabenCard.getSeiten(),
                coverCard.getValidIsbn()
        );

        Notification.show("„" + gespeichert.getTitel() + "“ wurde erfolgreich veröffentlicht!",
                        4000, Notification.Position.TOP_CENTER)
                .addThemeVariants(NotificationVariant.LUMO_SUCCESS);

        UI.getCurrent().navigate(BuchDetailsView.class, gespeichert.getIsbn());
    }
}