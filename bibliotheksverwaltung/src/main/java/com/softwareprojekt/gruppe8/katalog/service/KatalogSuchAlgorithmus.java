package com.softwareprojekt.gruppe8.katalog.service;

import com.softwareprojekt.gruppe8.bewertung.dto.RatingSummaryDto;
import com.softwareprojekt.gruppe8.katalog.entity.Autor;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.entity.Genre;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Gewichteter Such- und Ranking-Algorithmus für den Buchkatalog.
 * Kombiniert Facetten-Filter (Genre, Sprache, Bewertung, Leseprobe) mit einer
 * Relevanzbewertung aus Exakt-/Präfixtreffern, ISBN-Normalisierung, Multi-Token-Suche,
 * Levenshtein-basiertem Fuzzy-Matching und einem Qualitäts-Boost über Bewertungen.
 *
 * @author Marco Mijatovic
 */

@Service
public class KatalogSuchAlgorithmus {

    // Kapselt ein gefundenes Buch zusammen mit seinem berechneten Relevanz-Score.
    public record SuchErgebnis(Buch buch, double score) {}

    /**
     * Filtert die übergebene Bücherliste anhand der aktiven Facetten-Filter,
     * berechnet für jedes verbleibende Buch einen Relevanz-Score zur Suchanfrage
     * und sortiert das Ergebnis nach der gewählten Sortieroption.
     *
     * @param buecher         Liste aller zu durchsuchenden Bücher
     * @param rawQuery        unverarbeiteter Suchbegriff (Titel, Autor, ISBN, Verlag oder Beschreibung)
     * @param selectedGenres  ausgewählte Genre-Bezeichnungen (leer = alle Genres)
     * @param selectedSprache ausgewählte Sprache oder "Alle Sprachen"
     * @param bewertungFilter Mindestbewertungs-Filter (z. B. "Ab 4,0 Sterne")
     * @param nurMitLeseprobe true, um nur Bücher mit hinterlegter Leseprobe anzuzeigen
     * @param ratings         Map von Buch-ID auf die jeweilige Bewertungszusammenfassung
     * @param sortOption      Sortierkriterium (Standard: Relevanz)
     * @return gefilterte und sortierte Liste der SuchErgebnis-Einträge
     */
    public List<SuchErgebnis> sucheUndBewerte(List<Buch> buecher,
                                            String rawQuery,
                                            Set<String> selectedGenres,
                                            String selectedSprache,
                                            String bewertungFilter,
                                            boolean nurMitLeseprobe,
                                            Map<Long, RatingSummaryDto> ratings,
                                            String sortOption) {

        String query = normalize(rawQuery);
        String cleanQueryIsbn = rawQuery == null ? "" : rawQuery.replaceAll("[^0-9Xx]", "").toLowerCase();
        String[] queryTokens = query.isEmpty() ? new String[0] : query.split("\\s+");

        return buecher.stream()
                // 1. Facetten-Filter anwenden
                .filter(b -> selectedGenres.isEmpty()
                        || b.getGenres().stream().map(Genre::getBezeichnung).anyMatch(selectedGenres::contains))
                .filter(b -> matchesSprache(b, selectedSprache))
                .filter(b -> matchesRating(b, bewertungFilter, ratings))
                .filter(b -> !nurMitLeseprobe || (b.getLeseprobe() != null && !b.getLeseprobe().isBlank()))
                // 2. Relevanz-Score berechnen
                .map(b -> new SuchErgebnis(b, berechneRelevanzScore(b, query, cleanQueryIsbn, queryTokens, ratings.get(b.getId()))))
                // 3. Wenn Suchbegriff vorhanden, nur Treffer mit Score > 0 behalten
                .filter(res -> query.isEmpty() || res.score() > 0)
                // 4. Sortieren (nach Relevanz oder gewählter Sortieroption)
                .sorted(getComparator(sortOption))
                .toList();
    }

    /**
     * Berechnet den Relevanz-Score eines einzelnen Buches anhand mehrerer gewichteter
     * Kriterien (Titel, ISBN, Autor, Multi-Token- & Fuzzy-Matching, Bewertung).
     * Ohne Suchbegriff wird die Durchschnittsbewertung als leichter Sortierwert verwendet.
     */
    private double berechneRelevanzScore(Buch buch,
                                        String query,
                                        String cleanQueryIsbn,
                                        String[] tokens,
                                        RatingSummaryDto rating) {
        // Ohne Suchbegriff, leichte Sortierung nach Bewertung
        if (query.isEmpty()) {
            return rating != null && rating.averageRating() != null ? rating.averageRating() : 0.0;
        }

        double score = 0.0;
        String titel = normalize(buch.getTitel());
        String beschreibung = normalize(buch.getBeschreibung());
        String verlag = buch.getVerlag() != null ? normalize(buch.getVerlag().getName()) : "";

        // A) Exakte & Präfix-Treffer im Titel (höchste Gewichtung)
        if (titel.equals(query)) {
            score += 120.0;
        } else if (titel.startsWith(query)) {
            score += 85.0;
        } else if (titel.contains(query)) {
            score += 65.0;
        }

        // B) ISBN-Matching (ignoriert Bindestriche wie 978-3608939811 vs 9783608939811)
        if (!cleanQueryIsbn.isEmpty() && buch.getIsbn() != null) {
            String bookIsbn = buch.getIsbn().replaceAll("[^0-9Xx]", "").toLowerCase();
            if (bookIsbn.equals(cleanQueryIsbn)) {
                score += 150.0;
            } else if (cleanQueryIsbn.length() >= 4 && bookIsbn.contains(cleanQueryIsbn)) {
                score += 75.0;
            }
        }

        // C) Autoren-Matching (exakt, Teilstring oder Tippfehler)
        for (Autor autor : buch.getAutoren()) {
            String autorName = normalize(autor.getName());
            if (autorName.equals(query)) {
                score += 100.0;
            } else if (autorName.contains(query)) {
                score += 70.0;
            } else if (berechneAehnlichkeit(autorName, query) >= 0.72) {
                score += 50.0;
            }
        }

        // D) Multi-Token-Suche & Fuzzy-Matching (Tippfehler-Toleranz pro Wort)
        String[] titelWorte = titel.split("\\s+");
        int gematchteTokens = 0;

        for (String token : tokens) {
            if (token.length() < 2) continue;
            boolean tokenMatched = false;

            if (titel.contains(token)) {
                score += 25.0;
                tokenMatched = true;
            } else {
                // Fuzzy-Check gegen einzelne Wörter im Titel (z.B. "Hary" -> "Harry")
                for (String wort : titelWorte) {
                    if (wort.length() >= 3 && berechneAehnlichkeit(wort, token) >= 0.75) {
                        score += 18.0;
                        tokenMatched = true;
                        break;
                    }
                }
            }

            // Autor-Token-Check (z.B. "Rowling Stein")
            for (Autor autor : buch.getAutoren()) {
                if (normalize(autor.getName()).contains(token)) {
                    score += 22.0;
                    tokenMatched = true;
                }
            }

            if (!verlag.isEmpty() && verlag.contains(token)) {
                score += 10.0;
                tokenMatched = true;
            }

            if (!beschreibung.isEmpty() && beschreibung.contains(token)) {
                score += 6.0;
                tokenMatched = true;
            }

            if (tokenMatched) {
                gematchteTokens++;
            }
        }

        // Bonus, wenn ALLE eingegebenen Suchtokens irgendwo im Buch vorkommen
        if (tokens.length > 1 && gematchteTokens == tokens.length) {
            score += 30.0;
        }

        // E) Ganzes Titel-Fuzzy-Matching für starke Tippfehler (z.B. "Hary Poter")
        if (score == 0.0 && query.length() >= 4 && berechneAehnlichkeit(titel, query) >= 0.65) {
            score += 40.0 * berechneAehnlichkeit(titel, query);
        }

        // F) Qualitäts-Boost: Bei ähnlicher Textrelevanz ranken gut bewertete Bücher leicht höher
        if (score > 0.0 && rating != null && rating.averageRating() != null && rating.ratingCount() > 0) {
            score += rating.averageRating() * 1.5;
        }

        return score;
    }

    /**
     * Berechnet die normalisierte Ähnlichkeit (0.0 bis 1.0) basierend auf der Levenshtein-Distanz.
     *
     * @param s1 erster Vergleichsstring
     * @param s2 zweiter Vergleichsstring
     * @return Ähnlichkeitswert zwischen 0.0 (keine Übereinstimmung) und 1.0 (identisch)
     */
    public double berechneAehnlichkeit(String s1, String s2) {
        if (s1 == null || s2 == null) return 0.0;
        int maxLen = Math.max(s1.length(), s2.length());
        if (maxLen == 0) return 1.0; // um Division durch Null zu vermeiden
        int dist = levenshteinDistanz(s1, s2);
        return 1.0 - ((double) dist / maxLen);
    }

    /**
     * Berechnet die Levenshtein-Distanz (minimale Anzahl an Einfüge-, Lösch- und
     * Ersetzungsoperationen) zwischen zwei Strings mit speichereffizienter DP-Zeile.
     */
    private int levenshteinDistanz(String a, String b) {
        int[] dp = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) dp[j] = j;

        for (int i = 1; i <= a.length(); i++) {
            int prev = dp[0];
            dp[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int temp = dp[j];
                int cost = (a.charAt(i - 1) == b.charAt(j - 1)) ? 0 : 1;
                dp[j] = Math.min(Math.min(dp[j] + 1, dp[j - 1] + 1), prev + cost);
                prev = temp;
            }
        }
        return dp[b.length()];
    }

    // Normalisiert Eingabetexte durch Trimmen, Kleinschreibung und Zusammenfassen mehrfacher Leerzeichen
    private String normalize(String input) {
        return input == null ? "" : input.trim().toLowerCase().replaceAll("\\s+", " ");
    }

    // Prüft, ob ein Buch dem ausgewählten Sprachfilter entspricht
    private boolean matchesSprache(Buch b, String selectedSprache) {
        if (selectedSprache == null || "Alle Sprachen".equals(selectedSprache)) return true;
        return b.getSprache() != null && b.getSprache().toLowerCase().contains(selectedSprache.toLowerCase());
    }

    // Prüft, ob ein Buch die ausgewählte Mindestbewertung erfüllt
    private boolean matchesRating(Buch b, String bewertungFilter, Map<Long, RatingSummaryDto> ratings) {
        if (bewertungFilter == null || "Alle Bewertungen".equals(bewertungFilter)) return true;
        RatingSummaryDto summary = ratings.get(b.getId());
        if (summary == null || summary.averageRating() == null || summary.ratingCount() == 0) return false;
        if ("Ab 4,5 Sterne".equals(bewertungFilter)) return summary.averageRating() >= 4.5;
        if ("Ab 4,0 Sterne".equals(bewertungFilter)) return summary.averageRating() >= 4.0;
        return true;
    }

    // Gibt einen Comparator basierend auf dem Sortierkriterium zurück
    private Comparator<SuchErgebnis> getComparator(String sort) {
        if ("Titel (A–Z)".equals(sort)) {
            return Comparator.comparing(r -> r.buch().getTitel(), String.CASE_INSENSITIVE_ORDER);
        } else if ("Seitenzahl (aufsteigend)".equals(sort)) {
            return Comparator.comparing(r -> r.buch().getSeitenzahl() != null ? r.buch().getSeitenzahl() : Integer.MAX_VALUE);
        } else if ("Seitenzahl (absteigend)".equals(sort)) {
            return Comparator.comparing((SuchErgebnis r) -> r.buch().getSeitenzahl() != null ? r.buch().getSeitenzahl() : 0).reversed();
        }
        // Default: "Relevanz" -> höchster Score zuerst, bei Gleichstand alphabetisch
        return Comparator.comparingDouble(SuchErgebnis::score).reversed()
                .thenComparing(r -> r.buch().getTitel(), String.CASE_INSENSITIVE_ORDER);
    }
}