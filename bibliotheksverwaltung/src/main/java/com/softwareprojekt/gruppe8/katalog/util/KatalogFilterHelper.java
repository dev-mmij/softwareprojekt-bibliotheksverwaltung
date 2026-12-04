package com.softwareprojekt.gruppe8.katalog.util;

import com.softwareprojekt.gruppe8.bewertung.dto.RatingSummaryDto;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.entity.Genre;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class KatalogFilterHelper {

    private KatalogFilterHelper() {}

    public static List<Buch> filterAndSort(List<Buch> buecher,
                                        String query,
                                        Set<String> selectedGenres,
                                        String selectedSprache,
                                        String bewertungFilter,
                                        boolean nurMitLeseprobe,
                                        Map<Long, RatingSummaryDto> ratings,
                                        String sortOption) {
        String lowerQuery = query == null ? "" : query.trim().toLowerCase();

        return buecher.stream()
                .filter(b -> matchesQuery(b, lowerQuery))
                .filter(b -> selectedGenres.isEmpty()
                        || b.getGenres().stream().map(Genre::getBezeichnung).anyMatch(selectedGenres::contains))
                .filter(b -> matchesSprache(b, selectedSprache))
                .filter(b -> matchesRating(b, bewertungFilter, ratings))
                .filter(b -> !nurMitLeseprobe || (b.getLeseprobe() != null && !b.getLeseprobe().isBlank()))
                .sorted(getComparator(sortOption))
                .toList();
    }

    private static boolean matchesSprache(Buch b, String selectedSprache) {
        if (selectedSprache == null || "Alle Sprachen".equals(selectedSprache)) return true;
        if (b.getSprache() == null) return false;
        return b.getSprache().toLowerCase().contains(selectedSprache.toLowerCase());
    }

    private static boolean matchesQuery(Buch b, String q) {
        if (q.isEmpty()) return true;
        return (b.getTitel() != null && b.getTitel().toLowerCase().contains(q))
                || (b.getIsbn() != null && b.getIsbn().toLowerCase().contains(q))
                || b.getAutoren().stream().anyMatch(a -> a.getName().toLowerCase().contains(q));
    }

    private static boolean matchesRating(Buch b, String bewertungFilter, Map<Long, RatingSummaryDto> ratings) {
        if (bewertungFilter == null || "Alle Bewertungen".equals(bewertungFilter)) return true;
        RatingSummaryDto summary = ratings.get(b.getId());
        if (summary == null || summary.averageRating() == null || summary.ratingCount() == 0) return false;

        if ("Ab 4,5 Sterne".equals(bewertungFilter)) return summary.averageRating() >= 4.5;
        if ("Ab 4,0 Sterne".equals(bewertungFilter)) return summary.averageRating() >= 4.0;
        return true;
    }

    public static Comparator<Buch> getComparator(String sort) {
        if ("Titel (A–Z)".equals(sort)) {
            return Comparator.comparing(Buch::getTitel, String.CASE_INSENSITIVE_ORDER);
        } else if ("Seitenzahl (aufsteigend)".equals(sort)) {
            return Comparator.comparing(b -> b.getSeitenzahl() != null ? b.getSeitenzahl() : Integer.MAX_VALUE);
        } else if ("Seitenzahl (absteigend)".equals(sort)) {
            return Comparator.comparing((Buch b) -> b.getSeitenzahl() != null ? b.getSeitenzahl() : 0).reversed();
        }
        return (a, b) -> 0;
    }
}