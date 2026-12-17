package com.softwareprojekt.gruppe8.bibliothek.entity;

import com.softwareprojekt.gruppe8.konto.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

/**
 * Ein Regal ist eine eigene Sammlung von Büchern, die der Benutzer selbst benennt (z.B. "Klassiker").
 * Ein Buch kann in mehreren Regalen stehen.
 */

@Entity
// ein Benutzer kann nicht zwei Regale mit dem gleichen Namen haben
@Table(name = "regal",
        uniqueConstraints = @UniqueConstraint(columnNames = {"benutzer_id", "name"}))
public class Regal {

    // eigene ID, vergibt die Datenbank automatisch (IDENTITY = fortlaufende Nummer)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "regal_id")
    private Long id;

    // ein Benutzer hat viele Regale
    // Pflichtfeld und LAZY, wie beim Bibliothekseintrag
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "benutzer_id", nullable = false)
    private User benutzer;

    @Column(nullable = false)
    private String name;

    private String beschreibung; // freiwillig, darf leer bleiben

    @Column(name = "erstellt_am", nullable = false)
    private LocalDate erstelltAm;

    // ein Regal hat viele Bücher,
    // und ein Buch kann in vielen Regalen stehen (m:n)
    // dafür gibt es die Zwischentabelle regal_eintrag mit zwei Spalten: regal_id und eintrag_id
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "regal_eintrag",
            joinColumns = @JoinColumn(name = "regal_id"),
            inverseJoinColumns = @JoinColumn(name = "eintrag_id")
    )
    // Set = jedes Buch kann pro Regal nur einmal drin sein
    // = new HashSet<>() damit die Liste nie null ist, sondern am Anfang einfach leer
    private Set<Bibliothekseintrag> eintraege = new HashSet<>();

    // leerer Konstruktor braucht Hibernate
    public Regal() {}

    // Getter & Setter
    // kein setId, die Nummer vergibt nur die Datenbank
    public Long getId() { return id; }

    public User getBenutzer() { return benutzer; }

    public void setBenutzer(User benutzer) { this.benutzer = benutzer; }

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public String getBeschreibung() { return beschreibung; }

    public void setBeschreibung(String beschreibung) { this.beschreibung = beschreibung; }

    public LocalDate getErstelltAm() { return erstelltAm; }

    public void setErstelltAm(LocalDate erstelltAm) { this.erstelltAm = erstelltAm; }

    public Set<Bibliothekseintrag> getEintraege() { return eintraege; }

}