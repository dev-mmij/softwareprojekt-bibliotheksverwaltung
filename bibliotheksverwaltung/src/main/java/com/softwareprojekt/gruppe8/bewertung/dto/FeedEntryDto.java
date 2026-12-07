package com.softwareprojekt.gruppe8.bewertung.dto;

import java.time.Instant;

/**
 * Enthält die fertig aufbereiteten Daten eines Newsfeed-Eintrags, etwa Aktivitätstyp,
 * Nutzer mit Profilbild, Buch, Bewertung, Kommentar oder Ankündigung.
 *
 * @author Moritz Rohla
 */
public record FeedEntryDto(
        FeedActivityType type,
        Long activityId,
        Long actorId,
        String actorName,
        byte[] actorProfilbild,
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