package com.softwareprojekt.gruppe8.katalog.views.components.buchdetails;

import com.softwareprojekt.gruppe8.bewertung.dto.CommentDto;
import com.softwareprojekt.gruppe8.bewertung.service.CommentLikeService;
import com.softwareprojekt.gruppe8.bewertung.service.CommentService;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;

/**
 * Tab-Komponente auf der Buchdetailseite für Kommentare und Diskussionen.
 * Ermöglicht das Anzeigen, Erstellen, Bearbeiten, Löschen und Liken von Kommentaren.
 * 
 * @author Marco Mijatovic
 */
public class BuchKommentareTab extends VerticalLayout {

    private static final DateTimeFormatter ZEIT_FORMAT =
            DateTimeFormatter.ofPattern("dd.MM.yyyy · HH:mm").withZone(ZoneId.systemDefault());

    private final Long buchId;
    private final CommentService commentService;
    private final CommentLikeService commentLikeService;
    private final Consumer<Long> onCommentCountChanged;

    /**
     * Erstellt den Kommentar-Tab für ein Buch und lädt initial die ersten 50 Kommentare.
     *
     * @param buchId                ID des Buches
     * @param commentService        Service zum Laden, Erstellen, Bearbeiten und Löschen von Kommentaren
     * @param commentLikeService    Service zum Liken und Entliken von Kommentaren
     * @param onCommentCountChanged Callback, der die aktuelle Gesamtanzahl der Kommentare an die View meldet
     */
    public BuchKommentareTab(Long buchId,
                            CommentService commentService,
                            CommentLikeService commentLikeService,
                            Consumer<Long> onCommentCountChanged) {
        this.buchId = buchId;
        this.commentService = commentService;
        this.commentLikeService = commentLikeService;
        this.onCommentCountChanged = onCommentCountChanged;

        addClassName("buchdetails-card");
        setWidthFull();
        refresh();
    }

    /**
     * Lädt die Kommentare neu, aktualisiert den Zähler in der übergeordneten View
     * und baut den gesamten Tab-Inhalt neu auf.
     */
    public void refresh() {
        removeAll();

        var page = commentService.getCommentsForDisplay(buchId, 0, 50);
        onCommentCountChanged.accept(page.getTotalElements());

        H3 headline = new H3("Kommentare & Diskussion");
        headline.addClassName("buch-kommentare-tab__headline");

        TextArea kommentarFeld = new TextArea();
        kommentarFeld.setPlaceholder("Schreibe einen Kommentar zu diesem Buch ...");
        kommentarFeld.setWidthFull();
        kommentarFeld.addClassName("buch-kommentare-tab__textarea");

        Button postenBtn = new Button("Kommentar veröffentlichen", VaadinIcon.COMMENT.create(), e -> {
            String text = kommentarFeld.getValue() != null ? kommentarFeld.getValue().trim() : "";
            if (text.isEmpty()) {
                Notification.show("Bitte gib zuerst einen Text ein.");
                return;
            }
            try {
                commentService.createComment(buchId, text);
                Notification.show("Kommentar veröffentlicht.");
                refresh();
            } catch (Exception ex) {
                Notification.show(ex.getMessage() != null ? ex.getMessage() : "Kommentar konnte nicht gespeichert werden.");
            }
        });
        postenBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        postenBtn.addClassName("buchdetails-primary-btn");

        add(headline, kommentarFeld, postenBtn);

        if (page.isEmpty()) {
            Paragraph emptyHinweis = new Paragraph("Noch keine Kommentare vorhanden.");
            emptyHinweis.addClassName("buch-kommentare-tab__empty");
            add(emptyHinweis);
            return;
        }

        VerticalLayout liste = new VerticalLayout();
        liste.setPadding(false);
        liste.setWidthFull();
        liste.addClassName("buch-kommentare-tab__list");
        for (CommentDto comment : page.getContent()) {
            liste.add(createCommentItem(comment));
        }
        add(liste);
    }

    /**
     * Erzeugt die UI-Darstellung eines einzelnen Kommentars inklusive Zeitstempel,
     * Like-Button sowie Bearbeiten-/Löschen-Buttons (nur für eigene Kommentare).
     *
     * @param comment DTO des darzustellenden Kommentars
     * @return fertige UI-Komponente für den Kommentar
     */
    private Component createCommentItem(CommentDto comment) {
        VerticalLayout item = new VerticalLayout();
        item.addClassName("buchdetails-comment-item");
        item.setWidthFull();
        item.setSpacing(false);

        HorizontalLayout topRow = new HorizontalLayout();
        topRow.setWidthFull();
        topRow.setAlignItems(Alignment.CENTER);
        topRow.setJustifyContentMode(JustifyContentMode.BETWEEN);

        Span autorSpan = new Span(comment.authorName());
        autorSpan.addClassName("buch-kommentare-tab__autor");

        String zeitText = comment.createdAt() != null ? ZEIT_FORMAT.format(comment.createdAt()) : "";
        Span zeitSpan = new Span(zeitText);
        zeitSpan.addClassName("buch-kommentare-tab__zeit");

        HorizontalLayout metaLeft = new HorizontalLayout(autorSpan, zeitSpan);
        metaLeft.setAlignItems(Alignment.CENTER);
        metaLeft.addClassName("buch-kommentare-tab__meta-left");
        topRow.add(metaLeft);

        // Bearbeiten und Löschen nur für den Verfasser des Kommentars anzeigen
        if (comment.ownComment()) {
            Button editBtn = new Button("Bearbeiten", VaadinIcon.EDIT.create(), e -> openEditDialog(comment));
            editBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
            editBtn.addClassName("buch-kommentare-tab__edit-btn");

            Button deleteBtn = new Button("Löschen", VaadinIcon.TRASH.create(), e -> openDeleteDialog(comment));
            deleteBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE, ButtonVariant.LUMO_ERROR);
            deleteBtn.addClassName("buch-kommentare-tab__delete-btn");

            HorizontalLayout ownerActions = new HorizontalLayout(editBtn, deleteBtn);
            ownerActions.addClassName("buch-kommentare-tab__owner-actions");
            topRow.add(ownerActions);
        }

        Paragraph textPara = new Paragraph(comment.text());
        textPara.addClassName("buchdetails-comment-text");

        boolean liked = comment.likedByCurrentUser();
        Button likeBtn = new Button(
                String.valueOf(comment.likeCount()),
                (liked ? VaadinIcon.HEART : VaadinIcon.HEART_O).create()
        );
        likeBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
        likeBtn.addClassName("buch-kommentare-tab__like-btn");
        if (liked) {
            likeBtn.addClassName("buch-kommentare-tab__like-btn--liked");
        }

        likeBtn.addClickListener(e -> {
            try {
                if (liked) commentLikeService.unlikeComment(comment.commentId());
                else commentLikeService.likeComment(comment.commentId());
                refresh();
            } catch (Exception ex) {
                Notification.show(ex.getMessage() != null ? ex.getMessage() : "Aktion fehlgeschlagen.");
            }
        });

        item.add(topRow, textPara, likeBtn);
        return item;
    }

    /**
     * Öffnet einen Dialog zum Bearbeiten eines bestehenden eigenen Kommentars.
     *
     * @param comment der zu bearbeitende Kommentar
     */
    private void openEditDialog(CommentDto comment) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Kommentar bearbeiten");
        dialog.setWidth("480px");

        TextArea editFeld = new TextArea();
        editFeld.setValue(comment.text());
        editFeld.setWidthFull();
        editFeld.addClassName("buch-kommentare-tab__edit-textarea");
        dialog.add(editFeld);

        Button speichernBtn = new Button("Speichern", event -> {
            String neuerText = editFeld.getValue() != null ? editFeld.getValue().trim() : "";
            if (neuerText.isEmpty()) {
                Notification.show("Der Kommentar darf nicht leer sein.");
                return;
            }
            try {
                commentService.editComment(comment.commentId(), neuerText);
                Notification.show("Kommentar aktualisiert.");
                dialog.close();
                refresh();
            } catch (Exception ex) {
                Notification.show(ex.getMessage() != null ? ex.getMessage() : "Fehler beim Bearbeiten.");
            }
        });
        speichernBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        speichernBtn.addClassName("readly-dialog-confirm-btn");

        Button abbrechenBtn = new Button("Abbrechen", event -> dialog.close());
        abbrechenBtn.addClassName("readly-dialog-cancel-btn");

        dialog.getFooter().add(speichernBtn, abbrechenBtn);
        dialog.open();
    }

    /**
     * Öffnet einen Bestätigungsdialog vor dem unwiderruflichen Löschen eines eigenen Kommentars.
     *
     * @param comment der zu löschende Kommentar
     */
    private void openDeleteDialog(CommentDto comment) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Kommentar löschen?");
        dialog.add("Soll dein Kommentar wirklich unwiderruflich gelöscht werden?");

        Button jaBtn = new Button("Ja", event -> {
            try {
                commentService.deleteComment(comment.commentId());
                Notification.show("Kommentar gelöscht.");
                dialog.close();
                refresh();
            } catch (Exception ex) {
                Notification.show(ex.getMessage() != null ? ex.getMessage() : "Fehler beim Löschen.");
            }
        });
        jaBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        jaBtn.addClassName("readly-dialog-confirm-btn");

        Button neinBtn = new Button("Nein", event -> dialog.close());
        neinBtn.addClassName("readly-dialog-cancel-btn");

        dialog.getFooter().add(jaBtn, neinBtn);
        dialog.open();
    }
}