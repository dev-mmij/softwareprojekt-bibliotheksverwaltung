package com.softwareprojekt.gruppe8.bewertung.repository;

import com.softwareprojekt.gruppe8.bewertung.entity.CommentLike;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Stellt Abfragen zum Suchen, Zählen und Löschen von Kommentar-Likes bereit.
 *
 * @author Moritz Rohla
 */

public interface CommentLikeRepository extends JpaRepository<CommentLike, Long> {

    @Query(
            value = """
                    SELECT * FROM kommentar_gefaellt_mir
                    WHERE benutzer_id = :userId AND kommentar_id = :commentId
                    """,
            nativeQuery = true
    )
    Optional<CommentLike> findLike(@Param("userId") Long userId, @Param("commentId") Long commentId);

    @Query(
            value = "SELECT COUNT(*) FROM kommentar_gefaellt_mir WHERE kommentar_id = :commentId",
            nativeQuery = true
    )
    long countLikesByCommentId(@Param("commentId") Long commentId);

    // Vor dem Löschen eines Kommentars werden zuerst seine Likes entfernt.
    @Modifying(flushAutomatically = true)
    @Query(
            value = "DELETE FROM kommentar_gefaellt_mir WHERE kommentar_id = :commentId",
            nativeQuery = true
    )
    int deleteLikesByCommentId(@Param("commentId") Long commentId);

    // Likes, die der Nutzer selbst vergeben hat.
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Transactional
    @Query("DELETE FROM CommentLike l WHERE l.user.id = :userId")
    int loescheLikesVonNutzer(@Param("userId") Long userId);

    // Likes, die der Nutzer für seine eigenen Kommentare erhalten hat.
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Transactional
    @Query("DELETE FROM CommentLike l WHERE l.comment.user.id = :userId")
    int loescheLikesAufKommentarenVonNutzer(@Param("userId") Long userId);
}