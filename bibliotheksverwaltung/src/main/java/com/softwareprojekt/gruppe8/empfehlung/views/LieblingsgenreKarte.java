package com.softwareprojekt.gruppe8.empfehlung.views;

import com.softwareprojekt.gruppe8.empfehlung.dto.GenreAuswahlDto;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;

import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

@StyleSheet("styles/empfehlung/lieblingsgenre.css")
public class LieblingsgenreKarte extends Div {
    private final LieblingsgenreAuswahl auswahlFeld;
    private final Span genreZaehler;
    private final Button bestaetigung;

    public LieblingsgenreKarte(List<GenreAuswahlDto> genres, Set<Long> ausgewaehlteGenreIds, String kopfzeileText, String ueberschriftText, String beschreibungText,
                               String hinweisText, String buttonText, Consumer<Set<Long>> beiBestaetigung) {
        addClassName("lieblingsgenre-karte");
        Span kopfzeile = new Span(kopfzeileText);
        kopfzeile.addClassName("kopfzeile");
        H3 ueberschrift = new H3(ueberschriftText);
        ueberschrift.addClassName("ueberschrift");
        Paragraph beschreibung = new Paragraph(beschreibungText);
        beschreibung.addClassName("beschreibung");
        auswahlFeld = new LieblingsgenreAuswahl(genres, this::aktualisiereFusszeile);
        Hr trennlinie = new Hr();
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
        add(kopfzeile, ueberschrift, beschreibung, auswahlFeld, trennlinie, fusszeile);
        setAusgewaehlteGenreIds(ausgewaehlteGenreIds);
    }

    private void aktualisiereFusszeile(Set<Long> genreAuswahl) {
        int anzahlAusgewaehlterGenre = genreAuswahl.size();
        String zaehlerText = anzahlAusgewaehlterGenre == 0 ? "Noch kein Genre" :
                anzahlAusgewaehlterGenre == 1 ? anzahlAusgewaehlterGenre + " Genre" : anzahlAusgewaehlterGenre + " Genres";
        genreZaehler.setText(zaehlerText + " ausgewählt");
        bestaetigung.setEnabled(!genreAuswahl.isEmpty());
    }

    public void setAusgewaehlteGenreIds(Set<Long> genreIds) {
        auswahlFeld.setAusgewaehlteGenreIds(genreIds);
        aktualisiereFusszeile(genreIds);
    }
}
