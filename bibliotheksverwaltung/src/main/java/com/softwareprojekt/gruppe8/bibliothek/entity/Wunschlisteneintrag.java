package com.softwareprojekt.gruppe8.bibliothek.entity;

import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.konto.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDate;

/**
 * Ein Buch auf der Wunschliste eines Benutzers, also ein Buch, das er (noch) nicht besitzt.
 * Im ER-Modell ist das die Beziehung "wünscht sich" (Benutzer m:n Buch) mit dem Attribut "hinzugefügt am".
 */
@Entity
// jedes Buch kann pro Benutzer nur einmal auf der Wunschliste stehen
@Table(name = "wunschliste",
        uniqueConstraints = @UniqueConstraint(columnNames = {"benutzer_id", "buch_id"}))
public class Wunschlisteneintrag {

    // eigene ID statt eines Schlüssels aus Benutzer + Buch, war einfacher umzusetzen
    // doppelte Wünsche verhindert trotzdem die Regel oben bei @Table
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "wunsch_id")
    private Long id;

    // Pflichtfelder und LAZY
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "benutzer_id", nullable = false)
    private User benutzer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "buch_id", nullable = false)
    private Buch buch;

    // damit die neuesten Wünsche oben stehen
    @Column(name = "hinzugefuegt_am", nullable = false)
    private LocalDate hinzugefuegtAm;

    // leerer Konstruktor braucht Hibernate
    public Wunschlisteneintrag() {}

    // Getter & Setter
    // kein setId, die Nummer vergibt nur die Datenbank
    public Long getId() { return id; }

    public User getBenutzer() { return benutzer; }

    public void setBenutzer(User benutzer) { this.benutzer = benutzer; }

    public Buch getBuch() { return buch; }

    public void setBuch(Buch buch) { this.buch = buch; }

    public LocalDate getHinzugefuegtAm() { return hinzugefuegtAm; }

    public void setHinzugefuegtAm(LocalDate hinzugefuegtAm) { this.hinzugefuegtAm = hinzugefuegtAm; }
}