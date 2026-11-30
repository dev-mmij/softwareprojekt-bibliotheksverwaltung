package com.softwareprojekt.gruppe8.empfehlung.views;

import com.softwareprojekt.gruppe8.empfehlung.service.GenreAuswahl;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;

import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

public class LieblingsgenreKarte extends Div{
    public LieblingsgenreKarte(List<GenreAuswahl> genres, String kopfzeileText, String ueberschriftText, String beschreibungText,
                               String hinweisText, String buttonText, Consumer<Set<Long>> beiBestaetigung) {

        Span kopfzeile = new Span(kopfzeileText);
        H3 ueberschrift = new H3(ueberschriftText);
        Paragraph beschreibung  = new Paragraph(beschreibungText);
        LieblingsgenreAuswahl auswahlFeld = new LieblingsgenreAuswahl(genres, beiBestaetigung);
        Hr trennlinie = new Hr();
        Span genreZaehler = new Span();
        Span hinweis = new Span(hinweisText);
        VerticalLayout genreAuswahlErgebnis = new VerticalLayout(genreZaehler, hinweis);
        Button bestaetigung = new Button(buttonText);
        Div fusszeile = new Div(genreAuswahlErgebnis, bestaetigung);

        add(kopfzeile, ueberschrift, beschreibung, auswahlFeld, trennlinie, fusszeile);
    }

    private void aktualisiereFusszeile() {

    }
}
