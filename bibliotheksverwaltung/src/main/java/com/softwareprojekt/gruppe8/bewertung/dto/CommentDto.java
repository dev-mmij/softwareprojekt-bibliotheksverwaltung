package com.softwareprojekt.gruppe8.bewertung.dto;

import java.time.Instant;

/**
 * Enthält die Daten für die Anzeige eines Kommentars sowie die Information,
 * ob der angemeldete Nutzer ihn verfasst oder geliked hat.
 *
 * @author Moritz Rohla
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