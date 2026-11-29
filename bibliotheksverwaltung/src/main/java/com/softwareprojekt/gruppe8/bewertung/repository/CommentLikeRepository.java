package com.softwareprojekt.gruppe8.bewertung.repository;

import com.softwareprojekt.gruppe8.bewertung.entity.CommentLike;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface CommentLikeRepository extends JpaRepository<CommentLike, Long> {
    @Query(
            value = "SELECT * FROM kommentar_gefaellt_mir WHERE benutzer_id = :userId AND kommentar_id = :commentId",
            nativeQuery = true
    )
    Optional<CommentLike> findLike(@Param("userId") Long userId, @Param("commentId") Long commentId);

    @Query(
            value = "SELECT COUNT(*) FROM kommentar_gefaellt_mir WHERE kommentar_id = :commentId",
            nativeQuery = true
    )
    long countLikesByCommentId(@Param("commentId") Long commentId);
}