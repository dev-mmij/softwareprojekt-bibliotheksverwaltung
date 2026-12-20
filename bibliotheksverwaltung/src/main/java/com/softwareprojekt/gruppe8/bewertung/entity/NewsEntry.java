package com.softwareprojekt.gruppe8.bewertung.entity;

import com.softwareprojekt.gruppe8.data.AbstractEntity;
import com.softwareprojekt.gruppe8.konto.entity.User;
import jakarta.persistence.*;

import java.time.Instant;

/**
 * Speichert eine Ankündigung für den Newsfeed. Der ursprüngliche Autor
 * und der Erstellungszeitpunkt bleiben bei Änderungen erhalten.
 *
 * @author Moritz Rohla
 */

@Entity
@Table(name = "ankuendigung")
public class NewsEntry extends AbstractEntity {

    private static final int MAX_TITLE_LENGTH = 200;

    @Column(name = "titel", nullable = false, length = MAX_TITLE_LENGTH)
    private String title;

    @Column(name = "inhalt", nullable = false, columnDefinition = "TEXT")
    private String text;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "erstellt_von_id", nullable = false, updatable = false)
    private User author;

    @Column(name = "erstellt_am", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "geaendert_am", nullable = false)
    private Instant updatedAt;

    @PrePersist
    private void onCreate() {
        validateTitle(title);
        validateText(text);
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    private void onUpdate() {
        validateTitle(title);
        validateText(text);
        updatedAt = Instant.now();
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        validateTitle(title);
        this.title = title;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        validateText(text);
        this.text = text;
    }

    public User getAuthor() {
        return author;
    }

    public void setAuthor(User author) {
        this.author = author;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    private static void validateTitle(String title) {
        if (title == null || title.isBlank() || title.length() > MAX_TITLE_LENGTH) {
            throw new IllegalArgumentException(
                    "Der Titel darf nicht leer sein und höchstens " + MAX_TITLE_LENGTH + " Zeichen haben.");
        }
    }

    private static void validateText(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Der Ankündigungstext darf nicht leer sein.");
        }
    }
}