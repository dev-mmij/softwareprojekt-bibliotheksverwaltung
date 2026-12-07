package com.softwareprojekt.gruppe8.bewertung.dto;

/**
 * Fasst die Bewertungen eines Buches für den Katalog zusammen, nämlich die Anzahl
 * der Bewertungen und die durchschnittliche Bewertung.
 *
 * @author Moritz Rohla
 */

public record RatingSummaryDto(
        Long buchId,
        long ratingCount,
        Double averageRating
) {
}
