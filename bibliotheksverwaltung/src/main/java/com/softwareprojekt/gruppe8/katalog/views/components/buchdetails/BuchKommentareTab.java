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

public class BuchKommentareTab extends VerticalLayout {

    private static final DateTimeFormatter ZEIT_FORMAT =
            DateTimeFormatter.ofPattern("dd.MM.yyyy · HH:mm").withZone(ZoneId.systemDefault());

    private final Long buchId;
    private final CommentService commentService;
    private final CommentLikeService commentLikeService;
    private final Consumer<Long> onCommentCountChanged;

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

    public void refresh() {
        removeAll();

        var page = commentService.getCommentsForDisplay(buchId, 0, 50);
        onCommentCountChanged.accept(page.getTotalElements());

        H3 headline = new H3("Kommentare & Diskussion");
        headline.getStyle().set("margin", "0 0 0.5rem 0").set("color", "var(--readly-text)");

        TextArea kommentarFeld = new TextArea();
        kommentarFeld.setPlaceholder("Schreibe einen Kommentar zu diesem Buch ...");
        kommentarFeld.setWidthFull();
        kommentarFeld.setMinHeight("100px");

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
            emptyHinweis.getStyle().set("color", "var(--readly-text-sekundaer)").set("margin-top", "1rem");
            add(emptyHinweis);
            return;
        }

        VerticalLayout liste = new VerticalLayout();
        liste.setPadding(false);
        liste.setWidthFull();
        liste.getStyle().set("gap", "0.85rem").set("margin-top", "1.25rem");
        for (CommentDto comment : page.getContent()) {
            liste.add(createCommentItem(comment));
        }
        add(liste);
    }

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
        autorSpan.getStyle().set("font-weight", "600").set("color", "var(--readly-text)");

        String zeitText = comment.createdAt() != null ? ZEIT_FORMAT.format(comment.createdAt()) : "";
        Span zeitSpan = new Span(zeitText);
        zeitSpan.getStyle().set("font-size", "0.82rem").set("color", "var(--readly-text-sekundaer)");

        HorizontalLayout metaLeft = new HorizontalLayout(autorSpan, zeitSpan);
        metaLeft.setAlignItems(Alignment.CENTER);
        metaLeft.getStyle().set("gap", "0.5rem");
        topRow.add(metaLeft);

        if (comment.ownComment()) {
            Button editBtn = new Button("Bearbeiten", VaadinIcon.EDIT.create(), e -> openEditDialog(comment));
            editBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
            editBtn.getStyle().set("color", "var(--readly-text)").set("font-size", "0.82rem").set("cursor", "pointer");

            Button deleteBtn = new Button("Löschen", VaadinIcon.TRASH.create(), e -> openDeleteDialog(comment));
            deleteBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE, ButtonVariant.LUMO_ERROR);
            deleteBtn.getStyle().set("font-size", "0.82rem").set("cursor", "pointer");

            HorizontalLayout ownerActions = new HorizontalLayout(editBtn, deleteBtn);
            ownerActions.getStyle().set("gap", "0.25rem");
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
        likeBtn.getStyle()
                .set("color", liked ? "var(--readly-primaer)" : "var(--readly-text-sekundaer)")
                .set("font-size", "0.85rem")
                .set("cursor", "pointer");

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

    private void openEditDialog(CommentDto comment) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Kommentar bearbeiten");
        dialog.setWidth("480px");

        TextArea editFeld = new TextArea();
        editFeld.setValue(comment.text());
        editFeld.setWidthFull();
        editFeld.setMinHeight("110px");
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