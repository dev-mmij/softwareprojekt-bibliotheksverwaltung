package com.softwareprojekt.gruppe8.bewertung.dto;

import java.time.Instant;

/**
 * Enthält die Daten einer Ankündigung für die Verwaltungsoberfläche.
 * Die Version dient dazu, beim Bearbeiten oder Löschen zwischenzeitliche Änderungen zu erkennen.
 *
 * @author Moritz Rohla
 */

public record NewsEntryDto(
        Long id,
        int version,
        String title,
        String text,
        String authorName,
        Instant createdAt,
        Instant updatedAt
) {
}