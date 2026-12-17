package com.softwareprojekt.gruppe8.katalog.entity;

import com.softwareprojekt.gruppe8.konto.entity.User;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;

/**
 * AutorFollow-Entität, die die Beziehung zwischen einem Benutzer und einem Autor darstellt, dem der Benutzer folgt.
 * Diese Entität dient der Entkoppelung der Benutzer- und Autor-Entitäten und ermöglicht es, die Follower-Beziehungen zu verwalten.
 * 
 * @author Marco Mijatovic
 */

@Entity
@Table(
        name = "autor_follow",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "autor_id"})
)
public class AutorFollow {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "autor_id", nullable = false)
    private Autor autor;

    private LocalDateTime createdAt = LocalDateTime.now();

    // Getter und Setter
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public Autor getAutor() {
        return autor;
    }

    public void setAutor(Autor autor) {
        this.autor = autor;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}