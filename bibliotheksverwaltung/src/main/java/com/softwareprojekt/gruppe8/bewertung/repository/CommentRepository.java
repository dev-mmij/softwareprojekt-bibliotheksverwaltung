package com.softwareprojekt.gruppe8.bewertung.repository;

import com.softwareprojekt.gruppe8.bewertung.entity.Comment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Lädt sichtbare Buchkommentare und die zugehörigen Angaben zu Likes und Autor.
 *
 * @author Moritz Rohla
 */

public interface CommentRepository extends JpaRepository<Comment, Long> {

    @Query(
            value = """
                    SELECT * FROM buchkommentar
                    WHERE buch_id = :buchId AND status = 'VISIBLE'
                    ORDER BY erstellt_am DESC, id DESC
                    """,
            nativeQuery = true
    )
    List<Comment> findVisibleByBuchId(@Param("buchId") Long buchId);

    // Sperrt den Kommentar bis zum Ende der Transaktion für konkurrierende Änderungen.
    @Query(
            value = "SELECT * FROM buchkommentar WHERE id = :commentId FOR UPDATE",
            nativeQuery = true
    )
    Optional<Comment> findByIdForUpdate(@Param("commentId") Long commentId);

    // Den Anzeigenamen ermittelt der Service anhand der Autor-ID.
    interface CommentDisplayRow {
        Long getCommentId();
        String getText();
        Long getAuthorId();
        Instant getCreatedAt();
        Long getLikeCount();
        Boolean getLikedByCurrentUser();
        Boolean getOwnComment();
    }

    // Der LEFT JOIN berücksichtigt auch Kommentare ohne Likes.
    @Query(
            value = """
                    SELECT c.id AS "commentId",
                           c.text AS "text",
                           c.benutzer_id AS "authorId",
                           c.erstellt_am AS "createdAt",
                           COUNT(l.id) AS "likeCount",
                           COALESCE(BOOL_OR(l.benutzer_id = :currentUserId), FALSE)
                               AS "likedByCurrentUser",
                           COALESCE(c.benutzer_id = :currentUserId, FALSE)
                               AS "ownComment"
                    FROM buchkommentar c
                    LEFT JOIN kommentar_gefaellt_mir l ON l.kommentar_id = c.id
                    WHERE c.buch_id = :buchId AND c.status = 'VISIBLE'
                    GROUP BY c.id, c.benutzer_id
                    ORDER BY c.erstellt_am DESC, c.id DESC
                    """,
            countQuery = "SELECT COUNT(*) FROM buchkommentar WHERE buch_id = :buchId AND status = 'VISIBLE'",
            nativeQuery = true
    )
    Page<CommentDisplayRow> findVisibleForDisplay(
            @Param("buchId") Long buchId,
            @Param("currentUserId") Long currentUserId,
            Pageable pageable
    );

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Transactional
    @Query("DELETE FROM Comment c WHERE c.user.id = :userId")
    int loescheAlleVonNutzer(@Param("userId") Long userId);
}