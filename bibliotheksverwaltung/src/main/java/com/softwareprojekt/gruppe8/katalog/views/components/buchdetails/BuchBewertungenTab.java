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

import java.util.Locale;
import java.util.Optional;

public class BuchBewertungenTab extends VerticalLayout {

    private final Long buchId;
    private final RatingService ratingService;
    private final Runnable onRatingChanged;

    public BuchBewertungenTab(Long buchId, RatingService ratingService, Runnable onRatingChanged) {
        this.buchId = buchId;
        this.ratingService = ratingService;
        this.onRatingChanged = onRatingChanged;

        addClassName("buchdetails-card");
        setWidthFull();
        refresh();
    }

    public void refresh() {
        removeAll();
        onRatingChanged.run();

        Optional<Double> avgOpt = ratingService.getAverageRating(buchId);
        long count = ratingService.getRatingCount(buchId);
        Optional<Integer> ownStarsOpt = ratingService.getOwnStars(buchId);

        H3 headline = new H3("Bewertungen");
        headline.getStyle().set("margin", "0 0 0.5rem 0").set("color", "var(--readly-text)");

        Paragraph statsInfo = new Paragraph();
        statsInfo.getStyle().set("color", "var(--readly-text-sekundaer)").set("margin", "0 0 1rem 0");
        if (count == 0 || avgOpt.isEmpty()) {
            statsInfo.setText("Für dieses Buch wurden noch keine Bewertungen abgegeben.");
        } else {
            String avgFormatted = String.format(Locale.GERMAN, "%.1f", avgOpt.get());
            statsInfo.setText("Durchschnitt: ★ " + avgFormatted + " von 5 (" + count
                    + (count == 1 ? " Bewertung)" : " Bewertungen)"));
        }

        Span eigeneLabel = new Span(
                ownStarsOpt.isPresent()
                        ? "Deine Bewertung (" + ownStarsOpt.get() + " von 5 Sternen) – klicken zum Ändern:"
                        : "Deine Bewertung abgeben:"
        );
        eigeneLabel.getStyle().set("font-weight", "600").set("font-size", "0.92rem").set("color", "var(--readly-text)");

        HorizontalLayout sterneRow = new HorizontalLayout();
        sterneRow.setAlignItems(Alignment.CENTER);
        sterneRow.getStyle().set("gap", "0.25rem").set("margin", "0.25rem 0 0.75rem 0");

        int aktuelleSterne = ownStarsOpt.orElse(0);
        for (int i = 1; i <= 5; i++) {
            final int sternWert = i;
            boolean ausgewaehlt = sternWert <= aktuelleSterne;

            Button sternBtn = new Button(ausgewaehlt ? "★" : "☆");
            sternBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
            sternBtn.addClassName("buchdetails-star-btn");
            sternBtn.getStyle().set("color", ausgewaehlt ? "#c59b27" : "var(--readly-text-sekundaer)");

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

        add(headline, statsInfo, eigeneLabel, sterneRow);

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
            loeschenBtn.getStyle().set("cursor", "pointer");
            add(loeschenBtn);
        }
    }
}