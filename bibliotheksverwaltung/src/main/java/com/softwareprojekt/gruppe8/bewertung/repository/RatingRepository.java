package com.softwareprojekt.gruppe8.bewertung.repository;

import com.softwareprojekt.gruppe8.bewertung.entity.Rating;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.transaction.annotation.Transactional;

/**
 * Greift auf die Sternebewertungen zu: Sie sucht die Bewertung eines Nutzers für ein Buch,
 * berechnet Durchschnitt und Anzahl und liefert die Bewertungsübersicht aller Bücher.
 *
 * @author Moritz Rohla
 */

public interface RatingRepository extends JpaRepository<Rating, Long> {

    @Query(
            value = "SELECT * FROM bewertung WHERE benutzer_id = :userId AND buch_id = :buchId",
            nativeQuery = true
    )
    Optional<Rating> findRating(@Param("userId") Long userId, @Param("buchId") Long buchId);

    @Query(
            value = "SELECT CAST(AVG(sterne) AS DOUBLE PRECISION) FROM bewertung WHERE buch_id = :buchId",
            nativeQuery = true
    )
    Optional<Double> findAverageStarsByBuchId(@Param("buchId") Long buchId);

    @Query(
            value = "SELECT COUNT(*) FROM bewertung WHERE buch_id = :buchId",
            nativeQuery = true
    )
    long countRatingsByBuchId(@Param("buchId") Long buchId);

    // Eine Ergebniszeile enthält die Bewertungsübersicht für ein Buch.
    interface RatingSummaryRow {
        Long getBuchId();
        Long getRatingCount();
        Double getAverageRating();
    }

    // Alle Bücher mit einer einzigen Abfrage auswerten.
    @Query(
            value = """
                    SELECT b.buch_id AS "buchId",
                           COUNT(r.id) AS "ratingCount",
                           CAST(AVG(r.sterne) AS DOUBLE PRECISION) AS "averageRating"
                    FROM buch b
                    LEFT JOIN bewertung r ON r.buch_id = b.buch_id
                    GROUP BY b.buch_id
                    ORDER BY b.buch_id
                    """,
            nativeQuery = true
    )
    List<RatingSummaryRow> findAllRatingSummaries();

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Transactional
    @Query("DELETE FROM Rating r WHERE r.user.id = :userId")
    int loescheAlleVonNutzer(@Param("userId") Long userId);
}