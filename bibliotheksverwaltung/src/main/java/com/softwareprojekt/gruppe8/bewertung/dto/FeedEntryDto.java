package com.softwareprojekt.gruppe8.bewertung.dto;

import java.time.Instant;

/**
 * Beschreibt einen Newsfeed-Eintrag. Für Bewertungen, Kommentare, Likes und
 * Ankündigungen gibt es jeweils einen eigenen Record.
 *
 * @author Moritz Rohla
 */

public sealed interface FeedEntryDto {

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