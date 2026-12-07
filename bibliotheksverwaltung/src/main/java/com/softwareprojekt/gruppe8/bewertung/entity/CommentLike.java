package com.softwareprojekt.gruppe8.bewertung.entity;

import com.softwareprojekt.gruppe8.data.AbstractEntity;
import com.softwareprojekt.gruppe8.konto.entity.User;
import jakarta.persistence.*;
import java.time.Instant;

/**
 * Speichert, dass ein Nutzer einen Kommentar mit „Gefällt mir“ markiert hat. Pro Nutzer
 * und Kommentar ist nur ein Like möglich.
 *
 * @author Moritz Rohla
 */

@Entity
@Table(
        name = "kommentar_gefaellt_mir",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_kommentar_gefaellt_mir_benutzer_kommentar",
                columnNames = {"benutzer_id", "kommentar_id"}
        )
)
public class CommentLike extends AbstractEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "kommentar_id", nullable = false)
    private Comment comment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "benutzer_id", nullable = false)
    private User user;

    @Column(name = "erstellt_am", nullable = false, updatable = false)
    private Instant createdAt;

    public CommentLike() {
    }

    @PrePersist
    private void onCreate() {
        createdAt = Instant.now();
    }

    public Comment getComment() {
        return comment;
    }

    public void setComment(Comment comment) {
        this.comment = comment;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}