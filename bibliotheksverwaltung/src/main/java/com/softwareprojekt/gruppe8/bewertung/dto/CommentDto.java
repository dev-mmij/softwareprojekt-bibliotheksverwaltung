package com.softwareprojekt.gruppe8.bewertung.dto;

import java.time.Instant;

/**
 * Überträgt Kommentardaten einschließlich Autor, Erstellungszeitpunkt,
 * Likes und Informationen zum Bezug des angemeldeten Nutzers zum Kommentar.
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
