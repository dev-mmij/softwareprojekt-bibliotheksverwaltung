package com.softwareprojekt.gruppe8.katalog.service;

import com.softwareprojekt.gruppe8.bewertung.dto.RatingSummaryDto;
import com.softwareprojekt.gruppe8.katalog.entity.Autor;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.entity.Genre;
import com.softwareprojekt.gruppe8.katalog.entity.Verlag;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class KatalogSuchAlgorithmusTest {

    private KatalogSuchAlgorithmus algorithmus;
    private List<Buch> testBuecher;

    @BeforeEach
    void setUp() {
        algorithmus = new KatalogSuchAlgorithmus();

        Autor rowling = new Autor();
        rowling.setName("J.K. Rowling");

        Autor herbert = new Autor();
        herbert.setName("Frank Herbert");

        Genre fantasy = new Genre();
        fantasy.setBezeichnung("Fantasy");

        Genre scifi = new Genre();
        scifi.setBezeichnung("Science-Fiction");

        Verlag carlsen = new Verlag();
        carlsen.setName("Carlsen");

        Buch harryPotter = erstelleBuch(1L, "Harry Potter und der Stein der Weisen", "978-3551551672",
                "Ein Junge entdeckt, dass er ein Zauberer ist.", "Deutsch", 336, "Leseprobe...",
                carlsen, Set.of(rowling), Set.of(fantasy));

        Buch dune = erstelleBuch(2L, "Dune", "978-3608939811",
                "Der Wüstenplanet Arrakis und das Spice.", "Deutsch", 800, null,
                carlsen, Set.of(herbert), Set.of(scifi));

        Buch duneMessiah = erstelleBuch(3L, "Dune Messiah", "978-0593098233",
                "Die Fortsetzung von Dune.", "Englisch", 352, null,
                carlsen, Set.of(herbert), Set.of(scifi));

        testBuecher = List.of(harryPotter, dune, duneMessiah);
    }

    @Test
    void exakterTitelRanktVorTeilstringTreffer() {
        var ergebnisse = algorithmus.sucheUndBewerte(
                testBuecher, "Dune", Set.of(), "Alle Sprachen", "Alle Bewertungen", false, Map.of(), "Relevanz"
        );

        assertThat(ergebnisse).hasSize(2);
        assertThat(ergebnisse.get(0).buch().getTitel()).isEqualTo("Dune");
        assertThat(ergebnisse.get(1).buch().getTitel()).isEqualTo("Dune Messiah");
        assertThat(ergebnisse.get(0).score()).isGreaterThan(ergebnisse.get(1).score());
    }

    @Test
    void findetBuchTrotzTippfehlerDurchLevenshtein() {
        var ergebnisse = algorithmus.sucheUndBewerte(
                testBuecher, "Hary Poter", Set.of(), "Alle Sprachen", "Alle Bewertungen", false, Map.of(), "Relevanz"
        );

        assertThat(ergebnisse).isNotEmpty();
        assertThat(ergebnisse.get(0).buch().getTitel()).contains("Harry Potter");
    }

    @Test
    void findetBuchUeberKombinierteTokensAusAutorUndTitel() {
        var ergebnisse = algorithmus.sucheUndBewerte(
                testBuecher, "Rowling Stein", Set.of(), "Alle Sprachen", "Alle Bewertungen", false, Map.of(), "Relevanz"
        );

        assertThat(ergebnisse).hasSize(1);
        assertThat(ergebnisse.get(0).buch().getTitel()).isEqualTo("Harry Potter und der Stein der Weisen");
    }

    @Test
    void findetIsbnAuchOhneBindestriche() {
        var ergebnisse = algorithmus.sucheUndBewerte(
                testBuecher, "9783608939811", Set.of(), "Alle Sprachen", "Alle Bewertungen", false, Map.of(), "Relevanz"
        );

        assertThat(ergebnisse).hasSize(1);
        assertThat(ergebnisse.get(0).buch().getTitel()).isEqualTo("Dune");
    }

    @Test
    void filtertNachGenreSpracheLeseprobeUndMindestbewertung() {
        Map<Long, RatingSummaryDto> ratings = Map.of(
                1L, new RatingSummaryDto(1L, 12L, 4.8),
                2L, new RatingSummaryDto(2L, 5L, 4.2)
        );

        var ergebnisse = algorithmus.sucheUndBewerte(
                testBuecher, "", Set.of("Fantasy"), "Deutsch", "Ab 4,5 Sterne", true, ratings, "Relevanz"
        );

        assertThat(ergebnisse).hasSize(1);
        assertThat(ergebnisse.get(0).buch().getId()).isEqualTo(1L);
    }

    @Test
    void sortiertNachTitelAlphabetischUndNachSeitenzahl() {
        var nachTitel = algorithmus.sucheUndBewerte(
                testBuecher, "", Set.of(), "Alle Sprachen", "Alle Bewertungen", false, Map.of(), "Titel (A–Z)"
        );
        assertThat(nachTitel).extracting(r -> r.buch().getTitel())
                .containsExactly("Dune", "Dune Messiah", "Harry Potter und der Stein der Weisen");

        var nachSeitenAbsteigend = algorithmus.sucheUndBewerte(
                testBuecher, "", Set.of(), "Alle Sprachen", "Alle Bewertungen", false, Map.of(), "Seitenzahl (absteigend)"
        );
        assertThat(nachSeitenAbsteigend).extracting(r -> r.buch().getSeitenzahl())
                .containsExactly(800, 352, 336);
    }

    @Test
    void gibtLeereListeZurueckWennSuchbegriffNichtGefundenWird() {
        var ergebnisse = algorithmus.sucheUndBewerte(
                testBuecher, "QuantenphysikXYZ", Set.of(), "Alle Sprachen", "Alle Bewertungen", false, Map.of(), "Relevanz"
        );

        assertThat(ergebnisse).isEmpty();
    }

    @Test
    void findetBuchUeberVerlagOderBeschreibung() {
        var ergebnisse = algorithmus.sucheUndBewerte(
                testBuecher, "Arrakis Spice", Set.of(), "Alle Sprachen", "Alle Bewertungen", false, Map.of(), "Relevanz"
        );

        assertThat(ergebnisse).hasSize(1);
        assertThat(ergebnisse.get(0).buch().getTitel()).isEqualTo("Dune");
    }

    @Test
    void berechneAehnlichkeitBehandeltNullUndIdentischeStringsKorrekt() {
        assertThat(algorithmus.berechneAehnlichkeit(null, "Dune")).isEqualTo(0.0);
        assertThat(algorithmus.berechneAehnlichkeit("dune", "dune")).isEqualTo(1.0);
        assertThat(algorithmus.berechneAehnlichkeit("harry", "hary")).isGreaterThanOrEqualTo(0.75);
    }

    @Test
    void bewertungsQualitaetsBoostHebtBesserBewerteteBuecherAn() {
        Map<Long, RatingSummaryDto> ratings = Map.of(
                2L, new RatingSummaryDto(2L, 10L, 4.9),
                3L, new RatingSummaryDto(3L, 10L, 2.0)
        );

        var ergebnisse = algorithmus.sucheUndBewerte(
                testBuecher, "Herbert", Set.of(), "Alle Sprachen", "Alle Bewertungen", false, ratings, "Relevanz"
        );

        assertThat(ergebnisse).hasSize(2);
        assertThat(ergebnisse.get(0).buch().getId()).isEqualTo(2L);
        assertThat(ergebnisse.get(0).score()).isGreaterThan(ergebnisse.get(1).score());
    }

    private Buch erstelleBuch(Long id, String titel, String isbn, String beschreibung, String sprache,
                            Integer seitenzahl, String leseprobe, Verlag verlag, Set<Autor> autoren, Set<Genre> genres) {
        Buch b = new Buch();
        b.setId(id);
        b.setTitel(titel);
        b.setIsbn(isbn);
        b.setBeschreibung(beschreibung);
        b.setSprache(sprache);
        b.setSeitenzahl(seitenzahl);
        b.setLeseprobe(leseprobe);
        b.setVerlag(verlag);
        b.setAutoren(autoren);
        b.setGenres(genres);
        return b;
    }
}