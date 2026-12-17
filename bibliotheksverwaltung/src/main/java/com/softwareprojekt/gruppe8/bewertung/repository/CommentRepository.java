package com.softwareprojekt.gruppe8.bewertung.repository;

import com.softwareprojekt.gruppe8.bewertung.entity.Comment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.time.Instant;

/**
 * Greift auf die Kommentare von Büchern zu: Sie lädt sichtbare Kommentare, sperrt einen
 * Kommentar für Änderungen und liefert die Anzeigedaten mit Likes und Nutzerbezug.
 *
 * @author Moritz Rohla
 */
public interface CommentRepository extends JpaRepository<Comment, Long> {

    // Lädt alle sichtbaren Kommentare eines Buches, die neuesten zuerst.
    @Query(
            value = "SELECT * FROM buchkommentar WHERE buch_id = :buchId AND status = 'VISIBLE' ORDER BY erstellt_am DESC, id DESC",
            nativeQuery = true
    )
    List<Comment> findVisibleByBuchId(@Param("buchId") Long buchId);

    // Lädt einen Kommentar und sperrt die Zeile in der Datenbank bis zum Ende der Transaktion.
    // Andere Transaktionen, die denselben Kommentar ändern oder ebenfalls sperren wollen,
    // müssen warten, bis diese Transaktion abgeschlossen ist.
    @Query(
            value = "SELECT * FROM buchkommentar WHERE id = :commentId FOR UPDATE",
            nativeQuery = true
    )
    Optional<Comment> findByIdForUpdate(@Param("commentId") Long commentId);

    // Beschreibt die Werte, die die SQL-Abfrage pro Kommentar zurückliefert.
    // Der Name des Autors wird nicht in SQL gelesen, der Service löst ihn über die ID auf.
    interface CommentDisplayRow {
        Long getCommentId();
        String getText();
        Long getAuthorId();
        Instant getCreatedAt();
        Long getLikeCount();
        Boolean getLikedByCurrentUser();
        Boolean getOwnComment();
    }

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