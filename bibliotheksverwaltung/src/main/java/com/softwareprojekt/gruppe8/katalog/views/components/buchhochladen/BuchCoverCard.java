package com.softwareprojekt.gruppe8.katalog.views.components.buchhochladen;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;

/**
 * UI-Komponente zur Vorschau eines Buchcovers anhand der eingegebenen ISBN.
 * Lädt das Cover automatisch von Open Library, sobald eine gültige ISBN-10 oder ISBN-13
 * vorliegt. Andernfalls wird eine textbasierte Fallback-Vorschau mit Autor, Titel und Genre angezeigt.
 * 
 * @author Marco Mijatovic
 */
public class BuchCoverCard extends Div {

    private final Div previewBox = new Div();
    private final Span fallbackAuthor = new Span("Autor/in");
    private final Span fallbackTitle = new Span("Buchtitel");
    private final Span fallbackGenre = new Span("GENRE");
    private final Paragraph statusHint = new Paragraph("Wird automatisch geladen, sobald eine ISBN eingegeben wird");

    private String validIsbn;

    // Erstellt die Cover-Card und zeigt die Fallback-Vorschau an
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

    /**
     * Aktualisiert die Cover-Vorschau und die Fallback-Texte anhand der aktuellen Formulareingaben.
     * Bei einer gültigen ISBN-10 oder ISBN-13 wird das Cover über die Open Library API nachgeladen.
     */
    public void updateCover(String titel, String autor, String genre, String isbn) {
        String cleanTitel = titel != null ? titel.trim() : "";
        String cleanAutor = autor != null ? autor.trim() : "";
        fallbackTitle.setText(!cleanTitel.isEmpty() ? cleanTitel : "Buchtitel");
        fallbackAuthor.setText(!cleanAutor.isEmpty() ? cleanAutor : "Autor/in");
        fallbackGenre.setText(genre != null && !genre.isBlank() ? genre : "GENRE");

        // Keine ISBN eingegeben -> Fallback anzeigen
        if (isbn == null || isbn.isBlank()) {
            this.validIsbn = null;
            showFallbackCard();
            statusHint.setText("Wird automatisch geladen, sobald eine ISBN eingegeben wird");
            return;
        }

        // Trennzeichen entfernen und auf gültige ISBN-10- oder ISBN-13-Länge prüfen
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
        // Kaputtes Bild-Icon verstecken, falls Open Library kein Cover zu dieser ISBN findet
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
