package com.softwareprojekt.gruppe8.bewertung.dto;

import java.time.Instant;

/**
 * Stellt die Daten eines Kommentars für die Anzeige auf der Buchdetailseite bereit.
 * Keine JPA-Entitäten und erfordert kein Nachladen von Beziehungen.
 */
public record CommentDto(
        Long commentId,
        String text,
        String authorName,
        Instant createdAt,
        long likeCount,
        boolean likedByCurrentUser,
        boolean ownComment
) {
}
