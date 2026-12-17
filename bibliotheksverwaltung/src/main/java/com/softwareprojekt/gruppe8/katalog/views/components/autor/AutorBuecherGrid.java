package com.softwareprojekt.gruppe8.katalog.views.components.autor;

import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.views.BuchDetailsView;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;

import java.util.List;

/**
 * UI-Komponente zur Darstellung aller veröffentlichten Bücher eines Autors in einem Raster (Grid).
 * Ist die Liste leer, wird stattdessen ein entsprechender Hinweistext angezeigt.
 * 
 * @author Marco Mijatovic
 */
public class AutorBuecherGrid extends Div {

    /**
     * Erstellt den Bücher-Bereich für einen bestimmten Autor und rendert entweder
     * einen Leer-Hinweis oder die einzelnen Buchkarten im Grid.
     */
    public AutorBuecherGrid(String autorName, List<Buch> buecher) {
        addClassName("autor-books-section");

        H2 sectionTitle = new H2("Bücher von " + autorName);
        sectionTitle.addClassName("autor-section-title");
        add(sectionTitle);

        // Fallback-Anzeige, falls noch keine Bücher vorhanden sind
        if (buecher == null || buecher.isEmpty()) {
            Paragraph emptyHint = new Paragraph("Dieser Autor hat aktuell noch keine Bücher veröffentlicht.");
            emptyHint.addClassName("autor-empty-hint");
            add(emptyHint);
            return;
        }

        Div grid = new Div();
        grid.addClassName("autor-books-grid");

        for (Buch buch : buecher) {
            grid.add(createBookCard(buch));
        }

        add(grid);
    }

    /**
     * Erzeugt eine klickbare Buchkarte mit Cover, Titel und Metadaten (Sprache, ggf. Seitenzahl).
     * Ein Klick navigiert zur BuchDetailsView, sofern eine gültige ISBN vorhanden ist.
     *
     * @return Div als formatierte Buchkarte
     */
    private Div createBookCard(Buch buch) {
        Div card = new Div();
        card.addClassName("autor-book-item-card");

        Image cover = new Image(buch.getCoverUrl(), buch.getTitel());
        cover.addClassName("autor-book-cover");

        H3 title = new H3(buch.getTitel());
        title.addClassName("autor-book-title");

        // Metadaten mit Fallback für die Sprache und optionaler Seitenzahl zusammenbauen
        String sprache = buch.getSprache() != null ? buch.getSprache() : "Deutsch";
        String seiten = buch.getSeitenzahl() != null ? " · " + buch.getSeitenzahl() + " Seiten" : "";
        Span meta = new Span(sprache + seiten);
        meta.addClassName("autor-book-meta");

        card.add(cover, title, meta);

        // Navigation zur Detailseite nur bei vorhandener, nicht-leerer ISBN auslösen
        card.addClickListener(e -> {
            if (buch.getIsbn() != null && !buch.getIsbn().isBlank()) {
                UI.getCurrent().navigate(BuchDetailsView.class, buch.getIsbn());
            }
        });

        return card;
    }
}