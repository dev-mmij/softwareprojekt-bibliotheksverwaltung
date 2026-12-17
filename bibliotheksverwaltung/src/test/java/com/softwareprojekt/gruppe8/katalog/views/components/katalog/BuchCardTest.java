package com.softwareprojekt.gruppe8.katalog.views.components.katalog;

import com.softwareprojekt.gruppe8.bewertung.dto.RatingSummaryDto;
import com.softwareprojekt.gruppe8.bibliothek.service.BibliothekService;
import com.softwareprojekt.gruppe8.katalog.entity.Autor;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.entity.Genre;
import com.softwareprojekt.gruppe8.katalog.entity.Verlag;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Span;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class BuchCardTest {

    @Mock
    private BibliothekService bibliothekService;

    @Mock
    private AuthenticatedUser authenticatedUser;

    private Buch beispielBuch;

    @BeforeEach
    void setUp() {
        Autor autor = new Autor();
        autor.setName("Frank Herbert");

        Genre genre = new Genre();
        genre.setBezeichnung("Sci-Fi");

        Verlag verlag = new Verlag();
        verlag.setName("Heyne");

        beispielBuch = new Buch();
        beispielBuch.setId(1L);
        beispielBuch.setTitel("Dune");
        beispielBuch.setIsbn("9783453317178");
        beispielBuch.setSeitenzahl(800);
        beispielBuch.setVerlag(verlag);
        beispielBuch.setAutoren(Set.of(autor));
        beispielBuch.setGenres(Set.of(genre));
    }

    @Test
    void zeigtTitelMetadatenUndBewertungKorrektAn() {
        RatingSummaryDto rating = new RatingSummaryDto(1L, 14L, 4.7);
        BuchCard card = new BuchCard(beispielBuch, rating, new HashMap<>(), bibliothekService, authenticatedUser);

        List<String> texte = alleSpans(card).stream().map(Span::getText).toList();

        assertThat(texte).contains("Dune");
        assertThat(texte).anyMatch(t -> t.contains("Frank Herbert") && t.contains("Heyne") && t.contains("800 Seiten"));
        assertThat(texte).anyMatch(t -> t.contains("4,7 (14 Bewertungen)"));
        assertThat(texte).noneMatch(t -> t.contains("Score"));
    }

    @Test
    void zeigtTopTrefferBadgeBeiHohemRelevanzScore() {
        BuchCard card = new BuchCard(beispielBuch, null, new HashMap<>(), bibliothekService, authenticatedUser, 120.0);

        Span badge = alleSpans(card).stream()
                .filter(s -> s.getClassNames().contains("buch-score-badge"))
                .findFirst()
                .orElseThrow();

        assertThat(badge.getText()).contains("Top-Treffer").contains("120");
        assertThat(badge.getClassNames()).contains("top-treffer");
    }

    @Test
    void zeigtNormalenRelevanzScoreUnterAchtzig() {
        BuchCard card = new BuchCard(beispielBuch, null, new HashMap<>(), bibliothekService, authenticatedUser, 45.0);

        Span badge = alleSpans(card).stream()
                .filter(s -> s.getClassNames().contains("buch-score-badge"))
                .findFirst()
                .orElseThrow();

        assertThat(badge.getText()).isEqualTo("Relevanz-Score: 45");
        assertThat(badge.getClassNames()).doesNotContain("top-treffer");
    }

    @Test
    void zeigtGespeichertStatusWennBuchBereitsInBibliothekLiegt() {
        Map<Long, Long> gespeichertMap = new HashMap<>(Map.of(1L, 99L));
        BuchCard card = new BuchCard(beispielBuch, null, gespeichertMap, bibliothekService, authenticatedUser);

        List<String> buttonTexte = alleButtons(card).stream().map(Button::getText).toList();
        assertThat(buttonTexte).contains("Gespeichert");
    }

    private List<Span> alleSpans(Component root) {
        List<Span> result = new ArrayList<>();
        sammleKomponenten(root, Span.class, result);
        return result;
    }

    private List<Button> alleButtons(Component root) {
        List<Button> result = new ArrayList<>();
        sammleKomponenten(root, Button.class, result);
        return result;
    }

    private <T extends Component> void sammleKomponenten(Component current, Class<T> type, List<T> target) {
        if (type.isInstance(current)) {
            target.add(type.cast(current));
        }
        current.getChildren().forEach(child -> sammleKomponenten(child, type, target));
    }
}