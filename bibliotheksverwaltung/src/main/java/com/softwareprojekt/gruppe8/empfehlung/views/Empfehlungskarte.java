package com.softwareprojekt.gruppe8.empfehlung.views;

import com.softwareprojekt.gruppe8.empfehlung.dto.EmpfehlungDto;
import com.softwareprojekt.gruppe8.empfehlung.entity.Feedback;
import com.softwareprojekt.gruppe8.katalog.views.BuchDetailsView;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H4;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.RouterLink;

import java.util.function.Consumer;

/**
 * Stellt eine einzelne Empfehlung als Karte dar, mit Cover, Titel, Autoren, Genres und Begründung.
 * Der Benutzer kann die Empfehlung mit Daumen hoch oder runter bewerten und das Buch in seiner
 * Bibliothek speichern.
 *
 * @author Niklas Prell
 */
public class Empfehlungskarte extends Div {
    private static final String PLATZHALTER_COVER = "/images/cover-placeholder.png";

    private final Consumer<Feedback> beiFeedback;
    private final Consumer<Boolean> beiSpeichern;
    private final Consumer<Long> beiBuchOeffnen;
    private Feedback aktuellesFeedback;
    private boolean istGespeichert;
    private final Button daumenHoch;
    private final Button daumenRunter;
    private final Button speichernButton;

    /**
     * Erzeugt eine Karte für eine Empfehlung.
     *
     * @param empfehlungsdaten anzuzeigende Daten der Empfehlung
     * @param beiFeedback      wird mit dem neuen Feedback aufgerufen, wenn der Benutzer bewertet
     * @param beiSpeichern     wird mit {@code true} aufgerufen, wenn das Buch gespeichert wird,
     *                         und mit {@code false}, wenn es wieder entfernt wird
     * @param beiBuchOeffnen   wird mit der ID der Empfehlung aufgerufen, wenn der Benutzer die Detailseite des Buches öffnet
     */
    public Empfehlungskarte(EmpfehlungDto empfehlungsdaten, Consumer<Feedback> beiFeedback, Consumer<Boolean> beiSpeichern,
                            Consumer<Long> beiBuchOeffnen) {
        addClassName("empfehlungskarte");
        this.beiFeedback = beiFeedback;
        this.beiSpeichern = beiSpeichern;
        this.beiBuchOeffnen = beiBuchOeffnen;
        aktuellesFeedback = empfehlungsdaten.feedback();

        // Hinweis-Tag für Entdeckungsempfehlungen
        Span explorationTag = new Span(new Icon(VaadinIcon.COMPASS), new Span("Mal was Neues"));
        explorationTag.addClassName("exploration-tag");
        explorationTag.setVisible(empfehlungsdaten.istExploration());

        // Cover mit dazugehörigem Hintergrund
        Div buchCover = new Div();
        buchCover.addClassName("buch-cover");
        String coverUrl = empfehlungsdaten.buchCoverUrl();
        if (coverUrl != null && !coverUrl.isBlank()) {
            Image farbflaeche = new Image(coverUrl, "");
            farbflaeche.addClassName("cover-farbflaeche");
            Image cover = new Image(empfehlungsdaten.buchCoverUrl(), "Cover von " + empfehlungsdaten.buchTitel());
            cover.addClassName("cover-bild");
            cover.getElement().addEventListener("error", event -> {
                cover.setSrc(PLATZHALTER_COVER);
                farbflaeche.setSrc(PLATZHALTER_COVER);
            });
            buchCover.add(farbflaeche, cover);
        }

        // Titel mit Speichern-Button
        H4 buchTitel = new H4();
        // Der Titel führt zur Detailseite des Buches, sofern eine ISBN vorhanden ist
        if (empfehlungsdaten.isbn() != null && !empfehlungsdaten.isbn().isBlank()) {
            RouterLink buchLink = new RouterLink(empfehlungsdaten.buchTitel(), BuchDetailsView.class, empfehlungsdaten.isbn());
            buchLink.getElement().addEventListener("click", event -> beiBuchOeffnen.accept(empfehlungsdaten.empfehlungId()));
            buchTitel.add(buchLink);
        } else {
            buchTitel.setText(empfehlungsdaten.buchTitel());
        }
        buchTitel.addClassName("buch-titel");
        speichernButton = new Button(new Icon(VaadinIcon.BOOKMARK_O));
        speichernButton.addThemeVariants(ButtonVariant.LUMO_ICON, ButtonVariant.LUMO_TERTIARY);
        speichernButton.addClassName("speichern-button");
        speichernButton.setTooltipText("Zu meiner Bibliothek hinzufügen");
        speichernButton.setAriaLabel("Zu meiner Bibliothek hinzufügen"); // Barrierefreiheit
        speichernButton.addClickListener(e -> speichernKlick());
        Div titelZeile = new Div(buchTitel, speichernButton);
        titelZeile.addClassName("titel-zeile");

        // Autoren und Genres
        HorizontalLayout autorLeiste = new HorizontalLayout();
        for (String autor : empfehlungsdaten.autoren()) {
            Span autorSpan = new Span(autor);
            autorSpan.addClassName("buch-autor");
            autorLeiste.add(autorSpan);
        }
        HorizontalLayout genreLeiste = new HorizontalLayout();
        genreLeiste.addClassName("genre-leiste");
        for (String buchGenre : empfehlungsdaten.buchGenres()) {
            Span genreSpan = new Span(buchGenre);
            genreLeiste.add(genreSpan);
            genreSpan.addClassName("buch-genre");
        }

        // Begründung
        Paragraph empfehlungsGrund = new Paragraph(new Icon(VaadinIcon.INFO_CIRCLE_O), new Span(empfehlungsdaten.empfehlungsgrund()));
        empfehlungsGrund.addClassName("grund");

        // Passungsabfrage und Bewertungsbuttons
        Span passungsAbfrage = new Span("Passt das zu dir?");
        passungsAbfrage.addClassName("passung-frage");
        daumenHoch = new Button(new Icon(VaadinIcon.THUMBS_UP));
        daumenHoch.addClassName("bewerte-button");
        daumenHoch.addClassName("daumen-hoch");
        daumenHoch.setAriaLabel("Passt zu mir");
        daumenRunter = new Button(new Icon(VaadinIcon.THUMBS_DOWN));
        daumenRunter.addClassName("bewerte-button");
        daumenRunter.addClassName("daumen-runter");
        daumenRunter.setAriaLabel("Passt nicht zu mir");
        aktualisiereFeedbackButtons();
        daumenHoch.addClickListener(e -> feedbackKlick(Feedback.LIKE));
        daumenRunter.addClickListener(e -> feedbackKlick(Feedback.DISLIKE));
        HorizontalLayout buttonLeiste = new HorizontalLayout(daumenHoch, daumenRunter);
        buttonLeiste.addClassName("button-leiste");
        HorizontalLayout passungLeiste = new HorizontalLayout(passungsAbfrage, buttonLeiste);
        passungLeiste.addClassName("passung-leiste");

        // Zusammensetzen der Karte
        VerticalLayout buchDetails = new VerticalLayout(explorationTag, titelZeile, autorLeiste, genreLeiste, empfehlungsGrund, passungLeiste);
        buchDetails.addClassName("buch-details");
        HorizontalLayout inhalt = new HorizontalLayout(buchCover, buchDetails);
        inhalt.addClassName("karten-inhalt");
        add(inhalt);
    }

    /**
     * Setzt das angezeigte Feedback. Wird von der View aufgerufen, nachdem die Bewertung
     * gespeichert wurde, und für alle Karten desselben Buches übernommen.
     *
     * @param feedback neues Feedback
     */
    public void setzeFeedback(Feedback feedback) {
        aktuellesFeedback = feedback;
        aktualisiereFeedbackButtons();
    }

    /**
     * Setzt den angezeigten Speicherstatus. Wird von der View aufgerufen, nachdem das Buch
     * gespeichert oder entfernt wurde, und für alle Karten desselben Buches übernommen.
     *
     * @param istGespeichert {@code true}, wenn das Buch in der Bibliothek gespeichert ist
     */
    public void setzeGespeichert(boolean istGespeichert) {
        this.istGespeichert = istGespeichert;
        aktualisiereSpeichernButton();
    }

    /**
     * Verarbeitet einen Klick auf einen der beiden Bewertungsbuttons und meldet das neue Feedback an die View.
     * Ein erneuter Klick auf denselben Daumen nimmt die Bewertung zurück. Die Anzeige ändert sich erst,
     * wenn die View das Speichern über {@link #setzeFeedback(Feedback)} bestätigt.
     *
     * @param geklickt Feedback des geklickten Buttons
     */
    private void feedbackKlick(Feedback geklickt) {
        beiFeedback.accept(naechstesFeedback(aktuellesFeedback, geklickt));
    }

    /**
     * Verarbeitet einen Klick auf den Speichern-Button und meldet den gewünschten Speicherstatus an die View.
     * Die Anzeige ändert sich erst, wenn die View das Speichern über {@link #setzeGespeichert(boolean)} bestätigt.
     */
    private void speichernKlick() {
        beiSpeichern.accept(!istGespeichert);
    }

    /**
     * Markiert den Daumen, der dem aktuellen Feedback entspricht.
     */
    private void aktualisiereFeedbackButtons() {
        boolean like = aktuellesFeedback == Feedback.LIKE;
        boolean dislike = aktuellesFeedback == Feedback.DISLIKE;
        daumenHoch.setClassName("ausgewaehlt", like);
        daumenRunter.setClassName("ausgewaehlt", dislike);
        daumenHoch.getElement().setAttribute("aria-pressed", String.valueOf(like)); // Barrierefreiheit
        daumenRunter.getElement().setAttribute("aria-pressed", String.valueOf(dislike)); // Barrierefreiheit
    }

    /**
     * Passt Icon und Tooltip des Speichern-Buttons an den aktuellen Speicherstatus an.
     */
    private void aktualisiereSpeichernButton() {
        speichernButton.setIcon(istGespeichert ? new Icon(VaadinIcon.BOOKMARK) : new Icon(VaadinIcon.BOOKMARK_O));
        String beschriftung = istGespeichert ? "In Bibliothek gespeichert" : "Zu meiner Bibliothek hinzufügen";
        speichernButton.setTooltipText(beschriftung);
        speichernButton.setAriaLabel(beschriftung); // Barrierefreiheit
        speichernButton.getElement().setAttribute("aria-pressed", String.valueOf(istGespeichert)); // Barrierefreiheit
    }

    /**
     * Bestimmt das neue Feedback nach einem Klick.
     *
     * @param aktuell  bisheriges Feedback
     * @param geklickt Feedback des geklickten Daumens
     * @return {@code NICHT_BEWERTET}, wenn derselbe Daumen erneut geklickt wurde, sonst das geklickte Feedback
     */
    static Feedback naechstesFeedback(Feedback aktuell, Feedback geklickt) {
        return aktuell == geklickt ? Feedback.NICHT_BEWERTET : geklickt;
    }
}
