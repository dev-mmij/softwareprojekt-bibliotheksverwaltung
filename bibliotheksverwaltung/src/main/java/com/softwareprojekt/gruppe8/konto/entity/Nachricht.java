package com.softwareprojekt.gruppe8.konto.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "nachricht")
public class Nachricht {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "absender_id", nullable = false)
    private User absender;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empfaenger_id", nullable = false)
    private User empfaenger;

    @Column(nullable = false, length = 4000)
    private String inhalt;

    @Column(name = "gesendet_am", nullable = false)
    private LocalDateTime gesendetAm;

    @Column(nullable = false)
    private boolean gelesen = false;

    protected Nachricht() {
    }

    public Nachricht(User absender, User empfaenger, String inhalt) {
        this.absender = absender;
        this.empfaenger = empfaenger;
        this.inhalt = inhalt;
        this.gesendetAm = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public boolean isGelesen() {
        return gelesen;
    }

    public void setGelesen(boolean gelesen) {
        this.gelesen = gelesen;
    }

    public User getAbsender() {
        return absender;
    }

    public User getEmpfaenger() {
        return empfaenger;
    }

    public String getInhalt() {
        return inhalt;
    }

    public LocalDateTime getGesendetAm() {
        return gesendetAm;
    }
}