package com.softwareprojekt.gruppe8.empfehlung.views;

import com.softwareprojekt.gruppe8.empfehlung.dto.GenreAuswahlDto;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;

import java.util.*;
import java.util.function.Consumer;

public class LieblingsgenreAuswahl extends Div {
    private final Map<Long, Button> buttonsNachIds = new HashMap<>();
    private final Set<Long> ausgewaehlteGenreIds = new HashSet<>();
    private final Consumer<Set<Long>> beiAenderung;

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

    private void umschalten(Long genreId) {
        if (ausgewaehlteGenreIds.contains(genreId)) {
            ausgewaehlteGenreIds.remove(genreId);
        } else {
            ausgewaehlteGenreIds.add(genreId);
        }
        aktualisiereButtons();
        beiAenderung.accept(getAusgewaehlteGenreIds());
    }

    private void aktualisiereButtons() {
        for (Map.Entry<Long, Button> entry : buttonsNachIds.entrySet()) {
            boolean ausgewaehlt = ausgewaehlteGenreIds.contains(entry.getKey());
            Button genreButton = entry.getValue();
            genreButton.setClassName("ausgewaehlt", ausgewaehlt);
            genreButton.setIcon(ausgewaehlt ? new Icon(VaadinIcon.CHECK) : null);
        }
    }

    public Set<Long> getAusgewaehlteGenreIds() {
        return Set.copyOf(ausgewaehlteGenreIds);
    }

    public void setAusgewaehlteGenreIds(Set<Long> ausgewaehlteGenreIds) {
        this.ausgewaehlteGenreIds.clear();
        this.ausgewaehlteGenreIds.addAll(ausgewaehlteGenreIds);
        aktualisiereButtons();
    }
}
