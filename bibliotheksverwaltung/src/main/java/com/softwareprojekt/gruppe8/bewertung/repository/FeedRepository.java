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

    /*
     * Eine Zeile des Feeds. Je nach activityType sind nicht alle Felder gefüllt,
     * der Rest ist null:
     *   RATING        -> stars
     *   COMMENT       -> commentId, commentText
     *   COMMENT_LIKE  -> commentId, commentText, commentAuthorName
     *   ANNOUNCEMENT  -> announcementTitle, announcementText
     * activityId ist nur zusammen mit activityType eindeutig, weil jede Tabelle ihre
     * eigenen IDs hat.
     */

    interface FeedActivityRow {
        Long getActivityId();
        String getActivityType();
        Long getActorId();
        Long getBuchId();
        Integer getStars();
        String getCommentText();
        String getCommentAuthorName();
        Instant getCreatedAt();
        String getAnnouncementTitle();
        String getAnnouncementText();
    }

    /*
     * Feed für Nutzer, die Freunde haben.
     *
     * Die Abfrage klebt vier SELECTs mit UNION ALL aneinander, damit am Ende eine
     * gemeinsame Liste herauskommt, die nach Zeit sortiert ist:
     *   1. Bewertungen der Freunde
     *   2. Kommentare der Freunde
     *   3. Likes der Freunde auf Kommentare, mit dem Namen des Kommentarautors
     *   4. Ankündigungen
     *
     * Wichtig bei UNION ALL: Alle vier SELECTs brauchen gleich viele Spalten in
     * derselben Reihenfolge. Was ein Eintrag nicht hat, wird mit CAST(NULL AS ...)
     * aufgefüllt. Eine Bewertung hat zum Beispiel keinen Kommentartext, also steht dort
     * NULL. Der CAST ist nötig, damit die Datenbank den Typ der Spalte kennt.
     *
     * Die countQuery zählt dieselben vier Quellen einzeln und addiert sie, damit Spring
     * "Seite x von y" berechnen kann.
     */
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
                           a.announcement_text AS "announcementText"
                    FROM (
                        SELECT r.id AS activity_id, 'RATING' AS activity_type,
                               r.benutzer_id AS actor_id, r.buch_id, r.sterne AS stars,
                               CAST(NULL AS BIGINT) AS comment_id,
                               CAST(NULL AS TEXT) AS comment_text,
                               CAST(NULL AS TEXT) AS comment_author_name,
                               r.erstellt_am AS created_at,
                               CAST(NULL AS TEXT) AS announcement_title,
                               CAST(NULL AS TEXT) AS announcement_text
                        FROM bewertung r
                        WHERE r.benutzer_id IN (:friendIds)

                        UNION ALL

                        SELECT c.id, 'COMMENT', c.benutzer_id, c.buch_id,
                               CAST(NULL AS INTEGER), c.id, c.text,
                               CAST(NULL AS TEXT), c.erstellt_am,
                               CAST(NULL AS TEXT), CAST(NULL AS TEXT)
                        FROM buchkommentar c
                        WHERE c.benutzer_id IN (:friendIds)

                        UNION ALL

                        SELECT l.id, 'COMMENT_LIKE', l.benutzer_id, c.buch_id,
                               CAST(NULL AS INTEGER), c.id, c.text,
                               u.username, l.erstellt_am,
                               CAST(NULL AS TEXT), CAST(NULL AS TEXT)
                        FROM kommentar_gefaellt_mir l
                        JOIN buchkommentar c ON c.id = l.kommentar_id
                        JOIN application_user u ON u.id = c.benutzer_id
                        WHERE l.benutzer_id IN (:friendIds)

                        UNION ALL

                        SELECT n.id, 'ANNOUNCEMENT', n.erstellt_von_id,
                               CAST(NULL AS BIGINT), CAST(NULL AS INTEGER), CAST(NULL AS BIGINT),
                               CAST(NULL AS TEXT), CAST(NULL AS TEXT), n.erstellt_am,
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
                         WHERE c.benutzer_id IN (:friendIds))
                        +
                        (SELECT COUNT(*) FROM kommentar_gefaellt_mir l
                         JOIN buchkommentar c ON c.id = l.kommentar_id
                         JOIN application_user u ON u.id = c.benutzer_id
                         WHERE l.benutzer_id IN (:friendIds))
                        +
                        (SELECT COUNT(*) FROM ankuendigung)
                    """,
            nativeQuery = true
    )
    Page<FeedActivityRow> findFeedForFriends(
            @Param("friendIds") Collection<Long> friendIds,
            Pageable pageable
    );

    /*
     * Feed für Nutzer ohne Freunde: Es gibt nur Ankündigungen.
     * Eigene Abfrage, weil eine leere IN-Liste je nach Datenbank einen Fehler verursacht.
     */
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