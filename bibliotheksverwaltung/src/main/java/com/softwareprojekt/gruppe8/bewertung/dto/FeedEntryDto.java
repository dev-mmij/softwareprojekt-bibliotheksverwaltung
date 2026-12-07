package com.softwareprojekt.gruppe8.bewertung.dto;

import java.time.Instant;

// Fertige Daten eines Newsfeed-Eintrags

public record FeedEntryDto(
        FeedActivityType type,
        Long activityId,
        Long actorId,
        String actorName,
        Long buchId,
        String buchTitel,
        String isbn,
        String coverUrl,
        Integer stars,
        Long commentId,
        String commentText,
        String commentAuthorName,
        Instant createdAt,
        String announcementTitle,
        String announcementText
) {
}