package com.softwareprojekt.gruppe8.katalog.views.components.buchdetails;

import com.softwareprojekt.gruppe8.bewertung.service.RatingService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import org.springframework.security.access.AccessDeniedException;

import java.util.Locale;
import java.util.Optional;

/**
 * Tab-Komponente auf der Buchdetailseite zur Anzeige der Durchschnittsbewertung
 * sowie zum Abgeben, Ändern und Löschen der eigenen Sternebewertung (1–5 Sterne).
 * 
 * @author Marco Mijatovic
 */
public class BuchBewertungenTab extends VerticalLayout {

    private final Long buchId;
    private final RatingService ratingService;
    private final Runnable onRatingChanged;

    /**
     * Erstellt den Bewertungs-Tab für ein bestimmtes Buch und lädt alle Bewertungsdaten.
     *
     * @param buchId          ID des Buches, dessen Bewertungen angezeigt und verwaltet werden
     * @param ratingService   Service zum Laden, Speichern und Löschen von Bewertungen
     * @param onRatingChanged Callback, der nach Änderungen ausgelöst wird
     */
    public BuchBewertungenTab(Long buchId, RatingService ratingService, Runnable onRatingChanged) {
        this.buchId = buchId;
        this.ratingService = ratingService;
        this.onRatingChanged = onRatingChanged;

        addClassName("buchdetails-card");
        setWidthFull();
        refresh();
    }

    /**
     * Lädt die aktuellen Bewertungsdaten neu, benachrichtigt die übergeordnete View
     * und baut den Inhalt des Tabs vollständig neu auf.
     */
        public void refresh() {
        removeAll();
        onRatingChanged.run();

        Optional<Double> avgOpt = ratingService.getAverageRating(buchId);
        long count = ratingService.getRatingCount(buchId);

        // Prüfen, ob ein angemeldeter Nutzer eine eigene Bewertung hat (für Gäste abfangen)
        boolean angemeldet = true;
        Optional<Integer> ownStarsOpt = Optional.empty();
        try {
            ownStarsOpt = ratingService.getOwnStars(buchId);
        } catch (AccessDeniedException e) {
            angemeldet = false;
        }

        H3 headline = new H3("Bewertungen");
        headline.addClassName("buch-bewertungen-tab__headline");

        // Durchschnittsbewertung und Gesamtanzahl anzeigen (oder Fallback bei 0 Bewertungen)
        Paragraph statsInfo = new Paragraph();
        statsInfo.addClassName("buch-bewertungen-tab__stats");
        if (count == 0 || avgOpt.isEmpty()) {
            statsInfo.setText("Für dieses Buch wurden noch keine Bewertungen abgegeben.");
        } else {
            String avgFormatted = String.format(Locale.GERMAN, "%.1f", avgOpt.get());
            statsInfo.setText("Durchschnitt: ★ " + avgFormatted + " von 5 (" + count
                    + (count == 1 ? " Bewertung)" : " Bewertungen)"));
        }

        add(headline, statsInfo);

        // Nicht angemeldete Gäste sehen nur den Hinweis statt der Bewertungs-Buttons
        if (!angemeldet) {
            Paragraph loginHinweis = new Paragraph("Melde dich an, um dieses Buch zu bewerten.");
            loginHinweis.addClassName("buch-bewertungen-tab__label");
            add(loginHinweis);
            return;
        }

        Span eigeneLabel = new Span(
                ownStarsOpt.isPresent()
                        ? "Deine Bewertung (" + ownStarsOpt.get() + " von 5 Sternen) – klicken zum Ändern:"
                        : "Deine Bewertung abgeben:"
        );
        eigeneLabel.addClassName("buch-bewertungen-tab__label");

        // Interaktive 5-Sterne-Leiste aufbauen
        HorizontalLayout sterneRow = new HorizontalLayout();
        sterneRow.setAlignItems(Alignment.CENTER);
        sterneRow.addClassName("buch-bewertungen-tab__stars-row");

        int aktuelleSterne = ownStarsOpt.orElse(0);
        for (int i = 1; i <= 5; i++) {
            final int sternWert = i;
            boolean ausgewaehlt = sternWert <= aktuelleSterne;

            Button sternBtn = new Button(ausgewaehlt ? "★" : "☆");
            sternBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
            sternBtn.addClassNames(
                    "buchdetails-star-btn",
                    ausgewaehlt ? "buchdetails-star-btn--active" : "buchdetails-star-btn--inactive"
            );

            sternBtn.addClickListener(e -> {
                try {
                    ratingService.saveRating(buchId, sternWert);
                    Notification.show("Bewertung (" + sternWert + " Sterne) gespeichert.");
                    refresh();
                } catch (Exception ex) {
                    Notification.show(ex.getMessage() != null ? ex.getMessage() : "Bewertung konnte nicht gespeichert werden.");
                }
            });
            sterneRow.add(sternBtn);
        }

        add(eigeneLabel, sterneRow);

        // Löschen-Button nur anzeigen, wenn bereits eine eigene Bewertung vorhanden ist
        if (ownStarsOpt.isPresent()) {
            Button loeschenBtn = new Button("Eigene Bewertung löschen", VaadinIcon.TRASH.create(), e -> {
                try {
                    ratingService.deleteOwnRating(buchId);
                    Notification.show("Deine Bewertung wurde gelöscht.");
                    refresh();
                } catch (Exception ex) {
                    Notification.show(ex.getMessage() != null ? ex.getMessage() : "Fehler beim Löschen.");
                }
            });
            loeschenBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ERROR);
            loeschenBtn.addClassName("buch-bewertungen-tab__delete-btn");
            add(loeschenBtn);
        }
    }
}
