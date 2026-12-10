package com.softwareprojekt.gruppe8.empfehlung.views;

import com.softwareprojekt.gruppe8.empfehlung.dto.GenreAuswahlDto;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Auswahlfeld für Lieblingsgenres. Jedes Genre wird als Button angezeigt, der sich per Klick
 * aus- und abwählen lässt.
 *
 * @author Niklas Prell
 */
public class LieblingsgenreAuswahl extends Div {
    private final Map<Long, Button> buttonsNachIds = new HashMap<>();
    private final Set<Long> ausgewaehlteGenreIds = new HashSet<>();
    private final Consumer<Set<Long>> beiAenderung;

    /**
     * Erzeugt für jedes Genre einen Button.
     *
     * @param genres       alle Genres, die ausgewählt werden können
     * @param beiAenderung wird nach jedem Klick mit den IDs der ausgewählten Genres aufgerufen
     */
    public LieblingsgenreAuswahl(List<GenreAuswahlDto> genres, Consumer<Set<Long>> beiAenderung) {
        addClassName("lieblingsgenre-auswahl");
        this.beiAenderung = beiAenderung;
        for (GenreAuswahlDto genre : genres) {
            Button genreButton = new Button(genre.bezeichnung());
            genreButton.addClickListener(e -> umschalten(genre.id()));
            genreButton.addClassName("genre-chip");
            buttonsNachIds.put(genre.id(), genreButton);
            add(genreButton);
        }
    }

    /**
     * Liefert die aktuell ausgewählten Genres.
     *
     * @return unveränderliche Kopie der IDs der ausgewählten Genres
     */
    public Set<Long> getAusgewaehlteGenreIds() {
        return Set.copyOf(ausgewaehlteGenreIds);
    }

    /**
     * Setzt die Auswahl der Lieblingsgenres.
     *
     * @param ausgewaehlteGenreIds IDs der Genres, die ausgewählt sein sollen
     */
    public void setAusgewaehlteGenreIds(Set<Long> ausgewaehlteGenreIds) {
        this.ausgewaehlteGenreIds.clear();
        this.ausgewaehlteGenreIds.addAll(ausgewaehlteGenreIds);
        aktualisiereButtons();
    }

    /**
     * Wählt ein Genre aus oder ab und meldet die neue Auswahl.
     *
     * @param genreId ID des angeklickten Genres
     */
    private void umschalten(Long genreId) {
        if (ausgewaehlteGenreIds.contains(genreId)) {
            ausgewaehlteGenreIds.remove(genreId);
        } else {
            ausgewaehlteGenreIds.add(genreId);
        }
        aktualisiereButtons();
        beiAenderung.accept(getAusgewaehlteGenreIds());
    }

    /**
     * Markiert alle ausgewählten Buttons und entfernt die Markierung bei allen anderen.
     */
    private void aktualisiereButtons() {
        for (Map.Entry<Long, Button> eintrag : buttonsNachIds.entrySet()) {
            boolean ausgewaehlt = ausgewaehlteGenreIds.contains(eintrag.getKey());
            Button genreButton = eintrag.getValue();
            genreButton.setClassName("ausgewaehlt", ausgewaehlt);
            genreButton.setIcon(ausgewaehlt ? new Icon(VaadinIcon.CHECK) : null);
        }
    }
}
