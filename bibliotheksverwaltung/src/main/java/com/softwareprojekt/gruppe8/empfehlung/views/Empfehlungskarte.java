package com.softwareprojekt.gruppe8.empfehlung.views;

import com.softwareprojekt.gruppe8.empfehlung.domain.Feedback;
import com.softwareprojekt.gruppe8.empfehlung.service.Empfehlungsdaten;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;

import java.util.function.Consumer;

/**
 * Klasse zur Kapselung der grafischen Darstellung einer Empfehlung
 *
 * @author Niklas Prell
 */

public class Empfehlungskarte extends Div {
    private final Consumer<Feedback> beiFeedback;
    private final Consumer<Boolean> beiSpeichern;
    private Feedback aktuellesFeedback;
    private boolean istGespeichert;
    private final Button daumenHoch;
    private final Button daumenRunter;
    private final Button speichernButton;

    private static final String PLATZHALTER_COVER = "/images/cover-placeholder.png";

    public Empfehlungskarte(Empfehlungsdaten empfehlungsdaten, Consumer<Feedback> beiFeedback,  Consumer<Boolean> beiSpeichern) {
        addClassName("empfehlungskarte");
        this.beiFeedback = beiFeedback;
        this.beiSpeichern = beiSpeichern;
        aktuellesFeedback = empfehlungsdaten.getFeedback();

        Span explorationTag = new Span(new Icon(VaadinIcon.COMPASS), new Span("Mal was Neues"));
        explorationTag.addClassName("exploration-tag");
        explorationTag.setVisible(empfehlungsdaten.istExploration());

        Div buchCover = new Div();
        buchCover.addClassName("buch-cover");
        String coverUrl = empfehlungsdaten.getBuchCoverUrl();
        if (coverUrl != null && !coverUrl.isBlank()) {
            Image farbflaeche = new Image(coverUrl, "");
            farbflaeche.addClassName("cover-farbflaeche");
            Image cover = new Image(empfehlungsdaten.getBuchCoverUrl(), "Cover von " + empfehlungsdaten.getBuchTitel());
            cover.addClassName("cover-bild");
            cover.getElement().addEventListener("error", event -> {
                cover.setSrc(PLATZHALTER_COVER);
                farbflaeche.setSrc(PLATZHALTER_COVER);
            });
            buchCover.add(farbflaeche, cover);
        }


        H4 buchTitel = new H4(empfehlungsdaten.getBuchTitel());
        buchTitel.addClassName("buch-titel");

        speichernButton = new Button(new Icon(VaadinIcon.BOOKMARK_O));
        speichernButton.addThemeVariants(ButtonVariant.LUMO_ICON, ButtonVariant.LUMO_TERTIARY);
        speichernButton.addClassName("speichern-button");
        speichernButton.setTooltipText("Zu meiner Bibliothek hinzufügen");
        speichernButton.addClickListener(e -> speichernKlick());

        Div titelZeile = new Div(buchTitel, speichernButton);
        titelZeile.addClassName("titel-zeile");

        HorizontalLayout autorLeiste = new HorizontalLayout();
        for (String autor : empfehlungsdaten.getAutoren()) {
            Span autorSpan = new Span(autor);
            autorSpan.addClassName("buch-autor");
            autorLeiste.add(autorSpan);
        }


        HorizontalLayout genreLeiste = new HorizontalLayout();
        genreLeiste.addClassName("genre-leiste");
        for (String buchGenre : empfehlungsdaten.getBuchGenres()) {
            Span genreSpan = new Span(buchGenre);
            genreLeiste.add(genreSpan);
            genreSpan.addClassName("buch-genre");
        }

        Paragraph empfehlungsGrund = new Paragraph(new Icon(VaadinIcon.INFO_CIRCLE_O), new Span(empfehlungsdaten.getEmpfehlungsgrund()));
        empfehlungsGrund.addClassName("grund");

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

        VerticalLayout buchDetails = new VerticalLayout(explorationTag, titelZeile, autorLeiste, genreLeiste, empfehlungsGrund, passungLeiste);
        buchDetails.addClassName("buch-details");

        HorizontalLayout inhalt = new HorizontalLayout(buchCover, buchDetails);
        inhalt.addClassName("karten-inhalt");

        add(inhalt);
    }

    public void setzeFeedback(Feedback feedback) {
        aktuellesFeedback = feedback;
        aktualisiereFeedbackButtons();
    }

    public void setzeGespeichert(boolean istGespeichert) {
        this.istGespeichert = istGespeichert;
        aktualisiereFeedbackButtons();
    }

    private void feedbackKlick(Feedback geklickt) {
        aktuellesFeedback = naechstesFeedback(aktuellesFeedback, geklickt);
        aktualisiereFeedbackButtons();
        beiFeedback.accept(aktuellesFeedback);
    }

    private void aktualisiereFeedbackButtons() {
        daumenHoch.setClassName("ausgewaehlt", aktuellesFeedback == Feedback.LIKE);
        daumenRunter.setClassName("ausgewaehlt", aktuellesFeedback == Feedback.DISLIKE);
    }

    private void aktualisiereSpeichernButton() {
        speichernButton.setIcon(istGespeichert ? new Icon(VaadinIcon.BOOKMARK) : new Icon(VaadinIcon.BOOKMARK_O));
        String tooltipText = istGespeichert ? "In Bibliothek gespeichert" : "Zu meiner Bibliothek hinzufügen";
        speichernButton.setTooltipText(tooltipText);
    }

    private void speichernKlick() {
        istGespeichert = !istGespeichert;
        aktualisiereSpeichernButton();
        beiSpeichern.accept(istGespeichert);
    }

    //package-private fuer Unit-Tests
    static Feedback naechstesFeedback(Feedback aktuell, Feedback geklickt) {
        return aktuell == geklickt ? Feedback.NICHT_BEWERTET : geklickt;
    }
}
