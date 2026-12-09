package com.softwareprojekt.gruppe8.empfehlung.views;

import com.softwareprojekt.gruppe8.empfehlung.dto.GenreAuswahlDto;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Hr;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;

import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Karte, auf der ein Benutzer seine Lieblingsgenres auswählt. Sie zeigt dafür alle Genres,
 * zählt die bereits ausgewählten und lässt sich erst bestätigen, wenn mindestens ein Genre ausgewählt ist.
 * Die Texte werden von außen übergeben, damit die Karte sowohl beim ersten Einrichten als auch beim
 * späteren Ändern der Lieblingsgenres verwendet werden kann.
 *
 * @author Niklas Prell
 */
@StyleSheet("styles/empfehlung/lieblingsgenre.css")
public class LieblingsgenreKarte extends Div {
    private final LieblingsgenreAuswahl auswahlFeld;
    private final Span genreZaehler;
    private final Button bestaetigung;

    /**
     * Erzeugt die Karte mit allen Genres und markiert die bereits ausgewählten.
     *
     * @param genres               alle Genres, die ausgewählt werden können
     * @param ausgewaehlteGenreIds IDs der Genres, die zu Beginn ausgewählt sind
     * @param kopfzeileText        kleiner Text über der Überschrift
     * @param ueberschriftText     Überschrift der Karte
     * @param beschreibungText     erklärender Text unter der Überschrift
     * @param hinweisText          Hinweis neben dem Zähler
     * @param buttonText           Beschriftung des Bestätigungsbuttons
     * @param beiBestaetigung      wird mit den IDs der ausgewählten Genres aufgerufen, wenn der Benutzer bestätigt
     */
    public LieblingsgenreKarte(List<GenreAuswahlDto> genres, Set<Long> ausgewaehlteGenreIds, String kopfzeileText, String ueberschriftText, String beschreibungText,
                               String hinweisText, String buttonText, Consumer<Set<Long>> beiBestaetigung) {
        addClassName("lieblingsgenre-karte");

        // Kopfbereich
        Span kopfzeile = new Span(kopfzeileText);
        kopfzeile.addClassName("kopfzeile");
        H3 ueberschrift = new H3(ueberschriftText);
        ueberschrift.addClassName("ueberschrift");
        Paragraph beschreibung = new Paragraph(beschreibungText);
        beschreibung.addClassName("beschreibung");

        // Auswahlbereich
        auswahlFeld = new LieblingsgenreAuswahl(genres, this::aktualisiereFusszeile);
        Hr trennlinie = new Hr();

        // Fußzeile mit Zähler der ausgewählten Genres und dem Bestätigungsbutton
        genreZaehler = new Span();
        genreZaehler.addClassName("zaehler");
        Span hinweis = new Span(hinweisText);
        hinweis.addClassName("hinweis");
        Div genreAuswahlErgebnis = new Div(genreZaehler, hinweis);
        bestaetigung = new Button(buttonText);
        bestaetigung.addClickListener(e -> beiBestaetigung.accept(auswahlFeld.getAusgewaehlteGenreIds()));
        bestaetigung.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        bestaetigung.setIcon(new Icon(VaadinIcon.ARROW_RIGHT));
        bestaetigung.setIconAfterText(true);
        Div fusszeile = new Div(genreAuswahlErgebnis, bestaetigung);
        fusszeile.addClassName("fusszeile");

        // Hinzufügen der Elemente
        add(kopfzeile, ueberschrift, beschreibung, auswahlFeld, trennlinie, fusszeile);
        setAusgewaehlteGenreIds(ausgewaehlteGenreIds);
    }

    /**
     * Aktualisiert den Zähler der ausgewählten Genres und aktiviert den Bestätigungsbutton nur,
     * wenn mindestens ein Genre ausgewählt ist.
     *
     * @param genreAuswahl IDs der aktuell ausgewählten Genres
     */
    private void aktualisiereFusszeile(Set<Long> genreAuswahl) {
        int anzahlAusgewaehlterGenres = genreAuswahl.size();
        String zaehlerText = anzahlAusgewaehlterGenres == 0 ? "Noch kein Genre" :
                anzahlAusgewaehlterGenres == 1 ? anzahlAusgewaehlterGenres + " Genre" : anzahlAusgewaehlterGenres + " Genres";
        genreZaehler.setText(zaehlerText + " ausgewählt");
        bestaetigung.setEnabled(!genreAuswahl.isEmpty());
    }

    /**
     * Setzt die ausgewählten Genres und aktualisiert den Zähler und den Bestätigungsbutton.
     *
     * @param genreIds IDs der Genres, die ausgewählt sein sollen
     */
    public void setAusgewaehlteGenreIds(Set<Long> genreIds) {
        auswahlFeld.setAusgewaehlteGenreIds(genreIds);
        aktualisiereFusszeile(genreIds);
    }
}
