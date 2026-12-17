package com.softwareprojekt.gruppe8.bewertung.repository;

import com.softwareprojekt.gruppe8.bewertung.entity.CommentLike;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.transaction.annotation.Transactional;

/**
 * Greift auf die Likes von Kommentaren zu: Sie sucht den Like eines Nutzers, zählt
 * die Likes eines Kommentars und löscht alle Likes eines Kommentars.
 *
 * @author Moritz Rohla
 */

public interface CommentLikeRepository extends JpaRepository<CommentLike, Long> {
    @Query(
            value = "SELECT * FROM kommentar_gefaellt_mir WHERE benutzer_id = :userId AND kommentar_id = :commentId",
            nativeQuery = true
    )
    Optional<CommentLike> findLike(@Param("userId") Long userId, @Param("commentId") Long commentId);

    // Zählt, wie viele Benutzer einen Kommentar mit "Gefällt mir" markiert haben.
    @Query(
            value = "SELECT COUNT(*) FROM kommentar_gefaellt_mir WHERE kommentar_id = :commentId",
            nativeQuery = true
    )
    long countLikesByCommentId(@Param("commentId") Long commentId);

    // Löscht alle Likes eines Kommentars, z. B. bevor der Kommentar selbst gelöscht wird.
    // Offene Änderungen werden vorher in die Datenbank geschrieben (flushAutomatically).
    @Modifying(flushAutomatically = true)
    @Query(
            value = "DELETE FROM kommentar_gefaellt_mir WHERE kommentar_id = :commentId",
            nativeQuery = true
    )
    int deleteLikesByCommentId(@Param("commentId") Long commentId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Transactional
    @Query("DELETE FROM CommentLike l WHERE l.user.id = :userId")
    int loescheLikesVonNutzer(@Param("userId") Long userId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Transactional
    @Query("DELETE FROM CommentLike l WHERE l.comment.user.id = :userId")
    int loescheLikesAufKommentarenVonNutzer(@Param("userId") Long userId);
}