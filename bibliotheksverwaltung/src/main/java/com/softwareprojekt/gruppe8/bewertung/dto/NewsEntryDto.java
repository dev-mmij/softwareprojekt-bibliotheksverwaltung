package com.softwareprojekt.gruppe8.bewertung.dto;

import java.time.Instant;

// Ankündigungsdaten für die Verwaltungsoberfläche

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
