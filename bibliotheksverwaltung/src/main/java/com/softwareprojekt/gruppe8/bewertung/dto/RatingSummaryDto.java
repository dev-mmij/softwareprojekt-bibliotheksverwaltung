package com.softwareprojekt.gruppe8.bewertung.dto;

// Bewertungsübersicht eines Buches für den Katalog.

public record RatingSummaryDto(
        Long buchId,
        long ratingCount,
        Double averageRating
) {
}
