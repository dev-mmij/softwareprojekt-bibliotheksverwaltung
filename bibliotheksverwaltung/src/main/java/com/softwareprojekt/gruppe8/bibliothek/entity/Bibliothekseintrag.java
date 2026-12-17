package com.softwareprojekt.gruppe8.bibliothek.entity;

import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.konto.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
 * Ein Buch in der Bibliothek eines Benutzers.
 * Hier steht alles, was zu diesem Buch bei diesem Benutzer gehört: Lesestatus, Platz auf der Readlist und Daten.
 * Titel, Autoren usw. stehen nicht hier, sondern im Buch aus dem Katalog.
 * Eigene Klasse (und Tabelle), weil die Regale auf einzelne Einträge zeigen.
 */
@Entity
// jedes Buch kann pro Benutzer nur einmal in der Bibliothek sein
@Table(name = "bibliothekseintrag",
        uniqueConstraints = @UniqueConstraint(columnNames = {"benutzer_id", "buch_id"}))

public class Bibliothekseintrag {
    // eigene ID, vergibt die Datenbank automatisch (IDENTITY = fortlaufende Nummer)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "eintrag_id")
    private Long id;

    // ein Benutzer hat viele Einträge
    // LAZY = der Benutzer wird erst aus der Datenbank geladen, wenn man ihn wirklich braucht
    // optional = false / nullable = false = Pflichtfeld: jeder Eintrag gehört zu einem Benutzer
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "benutzer_id", nullable = false)
    private User benutzer;

    // jeder Eintrag gehört zu genau einem Buch
    // Pflichtfeld und LAZY, die Repositories laden Buch und Autoren mit @EntityGraph gleich mit
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "buch_id", nullable = false)
    private Buch buch;

    // speichert den Namen (z.B. GELESEN) als Text und nicht als Nummer,
    // so bleibt es richtig, auch wenn man die Reihenfolge im Enum ändert
    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private Lesestatus lesestatus;

    // Platz auf der Readlist (1, 2, 3 ...), gibt es nur bei "Möchte ich lesen", sonst leer
    // deshalb Integer statt int: int kann nicht leer (null) sein
    @Column(name = "readlist_position")
    private Integer readlistPosition;

    // die drei Daten setzt der BibliothekService automatisch beim Hinzufügen und beim Statuswechsel
    @Column(name = "hinzugefuegt_am", nullable = false)
    private LocalDate hinzugefuegtAm;

    @Column(name = "begonnen_am")
    private LocalDate begonnenAm;

    @Column(name = "beendet_am")
    private LocalDate beendetAm;

    // leerer Konstruktor: Hibernate erzeugt beim Laden aus der Datenbank zuerst ein leeres Objekt
    // und füllt dann die Felder
    public Bibliothekseintrag() {}

    // Getter & Setter
    // kein setId, die Nummer vergibt nur die Datenbank
    public Long getId() { return id; }

    public User getBenutzer() { return benutzer; }

    public void setBenutzer(User benutzer) { this.benutzer = benutzer; }

    public Buch getBuch() { return buch; }

    public void setBuch(Buch buch) { this.buch = buch; }

    public Lesestatus getLesestatus() { return lesestatus; }

    public void setLesestatus(Lesestatus lesestatus) { this.lesestatus = lesestatus; }

    public Integer getReadlistPosition() { return readlistPosition; }

    public void setReadlistPosition(Integer readlistPosition) { this.readlistPosition = readlistPosition; }

    public LocalDate getHinzugefuegtAm() { return hinzugefuegtAm; }

    public void setHinzugefuegtAm(LocalDate hinzugefuegtAm) { this.hinzugefuegtAm = hinzugefuegtAm; }

    public LocalDate getBegonnenAm() { return begonnenAm; }

    public void setBegonnenAm(LocalDate begonnenAm) { this.begonnenAm = begonnenAm; }

    public LocalDate getBeendetAm() { return beendetAm; }

    public void setBeendetAm(LocalDate beendetAm) { this.beendetAm = beendetAm; }
}