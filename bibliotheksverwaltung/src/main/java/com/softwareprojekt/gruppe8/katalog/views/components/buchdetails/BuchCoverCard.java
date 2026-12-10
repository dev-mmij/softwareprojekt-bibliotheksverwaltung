package com.softwareprojekt.gruppe8.katalog.views.components.buchdetails;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;

public class BuchCoverCard extends Div {

    private final Div previewBox = new Div();
    private final Span fallbackAuthor = new Span("Autor/in");
    private final Span fallbackTitle = new Span("Buchtitel");
    private final Span fallbackGenre = new Span("GENRE");
    private final Paragraph statusHint = new Paragraph("Wird automatisch geladen, sobald eine ISBN eingegeben wird");

    private String validIsbn;

    public BuchCoverCard() {
        addClassName("readly-upload-card");

        H3 heading = new H3("Buchcover");
        heading.addClassName("readly-upload-card-title");

        previewBox.addClassName("cover-preview-box");
        fallbackAuthor.addClassName("cover-fallback-author");
        fallbackTitle.addClassName("cover-fallback-title");
        fallbackGenre.addClassName("cover-fallback-genre");
        showFallbackCard();

        statusHint.addClassName("upload-meta-hint");

        Div wrapper = new Div(previewBox, statusHint);
        wrapper.addClassName("cover-upload-wrapper");

        add(heading, wrapper);
    }

    public void updateCover(String titel, String autor, String genre, String isbn) {
        String cleanTitel = titel != null ? titel.trim() : "";
        String cleanAutor = autor != null ? autor.trim() : "";
        fallbackTitle.setText(!cleanTitel.isEmpty() ? cleanTitel : "Buchtitel");
        fallbackAuthor.setText(!cleanAutor.isEmpty() ? cleanAutor : "Autor/in");
        fallbackGenre.setText(genre != null && !genre.isBlank() ? genre : "GENRE");

        if (isbn == null || isbn.isBlank()) {
            this.validIsbn = null;
            showFallbackCard();
            statusHint.setText("Wird automatisch geladen, sobald eine ISBN eingegeben wird");
            return;
        }

        String cleanIsbn = isbn.replaceAll("[^0-9Xx]", "");
        if (cleanIsbn.length() != 10 && cleanIsbn.length() != 13) {
            this.validIsbn = null;
            showFallbackCard();
            statusHint.setText("Bitte eine gültige 10- oder 13-stellige ISBN eingeben");
            return;
        }

        this.validIsbn = cleanIsbn;
        String url = "https://covers.openlibrary.org/b/isbn/" + cleanIsbn + "-L.jpg?default=false";

        Image img = new Image(url, "Buchcover");
        img.addClassName("cover-preview-img");
        img.getElement().setAttribute("onerror", "this.style.display='none'");

        previewBox.removeAll();
        previewBox.add(img);
        statusHint.setText("Cover geladen (ISBN: " + cleanIsbn + ")");
    }

    private void showFallbackCard() {
        previewBox.removeAll();
        previewBox.add(fallbackAuthor, fallbackTitle, fallbackGenre);
    }

    public String getValidIsbn() {
        return validIsbn;
    }
}