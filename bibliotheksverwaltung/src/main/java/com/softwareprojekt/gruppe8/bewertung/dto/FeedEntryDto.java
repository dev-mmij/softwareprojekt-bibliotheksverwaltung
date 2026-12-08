package com.softwareprojekt.gruppe8.bewertung.dto;

import java.time.Instant;

/**
 * Enthält die fertig aufbereiteten Daten eines Newsfeed-Eintrags. Jeder Aktivitätstyp
 * (Bewertung, Kommentar, Like, Ankündigung) hat einen eigenen Record mit genau den
 * Feldern, die er braucht.
 *
 * @author Moritz Rohla
 */
public sealed interface FeedEntryDto {

    Long activityId();

    Instant createdAt();

    record Actor(Long id, String name, byte[] profilbild) {
    }

    record BookInfo(Long id, String titel, String isbn, String coverUrl) {
    }

    record RatingEntry(Long activityId, Actor actor, BookInfo book, int stars,
                       Instant createdAt) implements FeedEntryDto {
    }

    record CommentEntry(Long activityId, Actor actor, BookInfo book, String text,
                        Instant createdAt) implements FeedEntryDto {
    }

    record CommentLikeEntry(Long activityId, Actor actor, BookInfo book, String commentText,
                            String commentAuthorName, Instant createdAt) implements FeedEntryDto {
    }

    record AnnouncementEntry(Long activityId, String title, String text,
                             Instant createdAt) implements FeedEntryDto {
    }
}