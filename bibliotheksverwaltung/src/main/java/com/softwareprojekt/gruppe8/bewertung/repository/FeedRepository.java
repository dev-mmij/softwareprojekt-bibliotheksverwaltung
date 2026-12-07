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
 * Lädt die Newsfeed-Aktivitäten seitenweise: Bewertungen, Kommentare und Likes der
 * Freunde sowie Ankündigungen. Ohne Freunde werden nur Ankündigungen geladen.
 *
 * @author Moritz Rohla
 */

public interface FeedRepository extends Repository<Rating, Long> {

    interface FeedActivityRow {
        Long getActivityId();
        String getActivityType();
        Long getActorId();
        Long getBuchId();
        Integer getStars();
        Long getCommentId();
        String getCommentText();
        String getCommentAuthorName();
        Instant getCreatedAt();
        String getAnnouncementTitle();
        String getAnnouncementText();
        String getActorUsername();
    }

    @Query(
            value = """
                    SELECT a.activity_id AS "activityId",
                           a.activity_type AS "activityType",
                           a.actor_id AS "actorId",
                           a.buch_id AS "buchId",
                           a.stars AS "stars",
                           a.comment_id AS "commentId",
                           a.comment_text AS "commentText",
                           a.comment_author_name AS "commentAuthorName",
                           a.created_at AS "createdAt",
                           a.announcement_title AS "announcementTitle",
                           a.announcement_text AS "announcementText",
                           a.actor_username AS "actorUsername"
                    FROM (
                        SELECT r.id AS activity_id, 'RATING' AS activity_type,
                               r.benutzer_id AS actor_id, r.buch_id, r.sterne AS stars,
                               CAST(NULL AS BIGINT) AS comment_id,
                               CAST(NULL AS TEXT) AS comment_text,
                               CAST(NULL AS TEXT) AS comment_author_name,
                               r.erstellt_am AS created_at,
                               CAST(NULL AS TEXT) AS announcement_title,
                               CAST(NULL AS TEXT) AS announcement_text,
                               CAST(NULL AS TEXT) AS actor_username
                        FROM bewertung r
                        WHERE r.benutzer_id IN (:friendIds)

                        UNION ALL

                        SELECT c.id, 'COMMENT', c.benutzer_id, c.buch_id,
                               CAST(NULL AS INTEGER), c.id, c.text,
                               CAST(NULL AS TEXT), c.erstellt_am,
                               CAST(NULL AS TEXT), CAST(NULL AS TEXT), CAST(NULL AS TEXT)
                        FROM buchkommentar c
                        WHERE c.benutzer_id IN (:friendIds) AND c.status = 'VISIBLE'

                        UNION ALL

                        SELECT l.id, 'COMMENT_LIKE', l.benutzer_id, c.buch_id,
                               CAST(NULL AS INTEGER), c.id, c.text,
                               u.username, l.erstellt_am,
                               CAST(NULL AS TEXT), CAST(NULL AS TEXT), CAST(NULL AS TEXT)
                        FROM kommentar_gefaellt_mir l
                        JOIN buchkommentar c ON c.id = l.kommentar_id
                        JOIN application_user u ON u.id = c.benutzer_id
                        WHERE l.benutzer_id IN (:friendIds) AND c.status = 'VISIBLE'

                        UNION ALL

                        SELECT n.id, 'ANNOUNCEMENT', n.erstellt_von_id,
                               CAST(NULL AS BIGINT), CAST(NULL AS INTEGER), CAST(NULL AS BIGINT),
                               CAST(NULL AS TEXT), CAST(NULL AS TEXT), n.erstellt_am,
                               n.titel, n.inhalt, u.username
                        FROM ankuendigung n
                        JOIN application_user u ON u.id = n.erstellt_von_id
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
                         JOIN application_user u ON u.id = c.benutzer_id
                         WHERE l.benutzer_id IN (:friendIds) AND c.status = 'VISIBLE')
                        +
                        (SELECT COUNT(*) FROM ankuendigung n
                         JOIN application_user u ON u.id = n.erstellt_von_id)
                    """,
            nativeQuery = true
    )
    Page<FeedActivityRow> findFeedForFriends(
            @Param("friendIds") Collection<Long> friendIds,
            Pageable pageable
    );
    // Ohne Freunde keine leere IN-Liste erzeugen, sondern nur Ankündigungen laden.
    @Query(
            value = """
                    SELECT n.id AS "activityId",
                           'ANNOUNCEMENT' AS "activityType",
                           n.erstellt_von_id AS "actorId",
                           CAST(NULL AS BIGINT) AS "buchId",
                           CAST(NULL AS INTEGER) AS "stars",
                           CAST(NULL AS BIGINT) AS "commentId",
                           CAST(NULL AS TEXT) AS "commentText",
                           CAST(NULL AS TEXT) AS "commentAuthorName",
                           n.erstellt_am AS "createdAt",
                           n.titel AS "announcementTitle",
                           n.inhalt AS "announcementText",
                           u.username AS "actorUsername"
                    FROM ankuendigung n
                    JOIN application_user u ON u.id = n.erstellt_von_id
                    ORDER BY n.erstellt_am DESC, n.id DESC
                    """,
            countQuery = """
                    SELECT COUNT(*) FROM ankuendigung n
                    JOIN application_user u ON u.id = n.erstellt_von_id
                    """,
            nativeQuery = true
    )
    Page<FeedActivityRow> findAnnouncementsForFeed(Pageable pageable);
}