//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.views;

import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;

// Stellt das vorhandene Abzeichensymbol in der Oberfläche dar.
final class AbzeichenDarstellung {

    private AbzeichenDarstellung() {
    }

    static Span symbol(String text) {
        Span symbol = new Span(text);
        symbol.addClassName("tagebuch-abzeichen-symbol");
        symbol.getElement().setAttribute("aria-hidden", "true");
        return symbol;
    }
    // Zeigt gesperrte Symbole nur als Silhouette mit einem gut sichtbaren Schloss.
    static Span sammlungsSymbol(String text, boolean erhalten) {
        Span vorschau = new Span(symbol(text));
        vorschau.addClassName("tagebuch-abzeichen-vorschau");
        if (!erhalten) {
            vorschau.addClassName("tagebuch-abzeichen-gesperrt");
            var schloss = VaadinIcon.LOCK.create();
            schloss.addClassName("tagebuch-abzeichen-schloss");
            schloss.getElement().setAttribute("aria-hidden", "true");
            vorschau.add(schloss);
        }
        vorschau.getElement().setAttribute("aria-hidden", "true");
        return vorschau;
    }
}
