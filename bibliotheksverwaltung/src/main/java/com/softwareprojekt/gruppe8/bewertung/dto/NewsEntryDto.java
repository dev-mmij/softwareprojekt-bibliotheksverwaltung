package com.softwareprojekt.gruppe8.bewertung.dto;

import java.time.Instant;

/**
 * Überträgt die Daten einer Ankündigung für die Verwaltungsoberfläche, etwa Titel,
 * Text, Autor, Version sowie Erstellungs- und Änderungszeitpunkt.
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
