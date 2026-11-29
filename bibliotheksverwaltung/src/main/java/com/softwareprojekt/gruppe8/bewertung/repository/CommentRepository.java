package com.softwareprojekt.gruppe8.bewertung.repository;

import com.softwareprojekt.gruppe8.bewertung.entity.Comment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;


public interface CommentRepository extends JpaRepository<Comment, Long> {
    @Query(
            value = "SELECT * FROM buchkommentar WHERE buch_id = :buchId AND status = 'VISIBLE' ORDER BY erstellt_am DESC, id DESC",
            nativeQuery = true
    )
    List<Comment> findVisibleByBuchId(@Param("buchId") Long buchId);
}