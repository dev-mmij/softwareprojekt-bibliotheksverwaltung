package com.softwareprojekt.gruppe8.konto.entity;

import jakarta.persistence.*;

@Entity
@Table(
        name = "stummschaltung",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_stummschaltung_nutzer_freund",
                columnNames = {"nutzer_id", "freund_id"}
        )
)
public class Stummschaltung {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "nutzer_id", nullable = false)
    private User nutzer;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "freund_id", nullable = false)
    private User freund;

    protected Stummschaltung() {
    }

    public Stummschaltung(User nutzer, User freund) {
        this.nutzer = nutzer;
        this.freund = freund;
    }

    public Long getId() {
        return id;
    }

    public User getNutzer() {
        return nutzer;
    }

    public User getFreund() {
        return freund;
    }
}