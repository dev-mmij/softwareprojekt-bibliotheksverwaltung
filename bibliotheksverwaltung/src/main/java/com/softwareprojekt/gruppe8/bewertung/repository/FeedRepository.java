package com.softwareprojekt.gruppe8.bewertung.repository;

import com.softwareprojekt.gruppe8.bewertung.entity.Rating;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;

/**
 * Lädt Ankündigungen und Aktivitäten aus dem Freundeskreis seitenweise für den Newsfeed.
 *
 * @author Moritz Rohla
 */

public interface FeedRepository extends Repository<Rating, Long> {

    // Erst die Kombination aus Aktivitätstyp und ID identifiziert einen Eintrag eindeutig.
    interface FeedActivityRow {
        Long getActivityId();
        String getActivityType();
        Long getActorId();
        Long getBuchId();
        Integer getStars();
        String getCommentText();
        Long getCommentAuthorId();
        Instant getCreatedAt();
        String getAnnouncementTitle();
        String getAnnouncementText();
    }

    /*
     * UNION ALL verbindet Bewertungen, Kommentare, Likes und Ankündigungen vor dem Blättern.
     * Die Platzhalter sorgen dafür, dass die Spalten in allen vier Abfragen zusammenpassen.
     * Bei gleicher Uhrzeit bestimmen Typ und ID die Reihenfolge.
     * Die Zählabfrage muss dieselben Filter verwenden, damit die Seitenzahl stimmt.
     */
    @Query(
            value = """
                    SELECT a.activity_id AS "activityId",
                           a.activity_type AS "activityType",
                           a.actor_id AS "actorId",
                           a.buch_id AS "buchId",
                           a.stars AS "stars",
                           a.comment_text AS "commentText",
                           a.comment_author_id AS "commentAuthorId",
                           a.created_at AS "createdAt",
                           a.announcement_title AS "announcementTitle",
                           a.announcement_text AS "announcementText"
                    FROM (
                        SELECT r.id AS activity_id, 'RATING' AS activity_type,
                               r.benutzer_id AS actor_id, r.buch_id, r.sterne AS stars,
                               CAST(NULL AS TEXT) AS comment_text,
                               CAST(NULL AS BIGINT) AS comment_author_id,
                               r.erstellt_am AS created_at,
                               CAST(NULL AS TEXT) AS announcement_title,
                               CAST(NULL AS TEXT) AS announcement_text
                        FROM bewertung r
                        WHERE r.benutzer_id IN (:friendIds)

                        UNION ALL

                        SELECT c.id, 'COMMENT', c.benutzer_id, c.buch_id,
                               CAST(NULL AS INTEGER), c.text,
                               CAST(NULL AS BIGINT), c.erstellt_am,
                               CAST(NULL AS TEXT), CAST(NULL AS TEXT)
                        FROM buchkommentar c
                        WHERE c.benutzer_id IN (:friendIds) AND c.status = 'VISIBLE'

                        UNION ALL

                        SELECT l.id, 'COMMENT_LIKE', l.benutzer_id, c.buch_id,
                               CAST(NULL AS INTEGER), c.text,
                               c.benutzer_id, l.erstellt_am,
                               CAST(NULL AS TEXT), CAST(NULL AS TEXT)
                        FROM kommentar_gefaellt_mir l
                        JOIN buchkommentar c ON c.id = l.kommentar_id
                        WHERE l.benutzer_id IN (:friendIds) AND c.status = 'VISIBLE'

                        UNION ALL

                        SELECT n.id, 'ANNOUNCEMENT', n.erstellt_von_id,
                               CAST(NULL AS BIGINT), CAST(NULL AS INTEGER),
                               CAST(NULL AS TEXT), CAST(NULL AS BIGINT), n.erstellt_am,
                               n.titel, n.inhalt
                        FROM ankuendigung n
                    ) a
                    ORDER BY a.created_at DESC, a.activity_type ASC, a.activity_id DESC
                    """,
            countQuery = """
                    SELECT
                        (SELECT COUNT(*) FROM bewertung r
                         WHERE r.benutzer_id IN (:friendIds))
                        +
                        (SELECT COUNT(*) FROM buchkommentar c
                         WHERE c.benutzer_id IN (:friendIds) AND c.status = 'VISIBLE')
                        +
                        (SELECT COUNT(*) FROM kommentar_gefaellt_mir l
                         JOIN buchkommentar c ON c.id = l.kommentar_id
                         WHERE l.benutzer_id IN (:friendIds) AND c.status = 'VISIBLE')
                        +
                        (SELECT COUNT(*) FROM ankuendigung)
                    """,
            nativeQuery = true
    )
    Page<FeedActivityRow> findFeedForFriends(
            @Param("friendIds") Collection<Long> friendIds,
            Pageable pageable
    );

    // Ohne Freunde laden wir nur Ankündigungen und vermeiden eine leere IN-Liste.
    @Query(
            value = """
                    SELECT n.id AS "activityId",
                           'ANNOUNCEMENT' AS "activityType",
                           n.erstellt_am AS "createdAt",
                           n.titel AS "announcementTitle",
                           n.inhalt AS "announcementText"
                    FROM ankuendigung n
                    ORDER BY n.erstellt_am DESC, n.id DESC
                    """,
            countQuery = "SELECT COUNT(*) FROM ankuendigung",
            nativeQuery = true
    )
    Page<FeedActivityRow> findAnnouncementsForFeed(Pageable pageable);
}