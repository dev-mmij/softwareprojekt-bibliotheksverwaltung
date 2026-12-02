//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.domain;

import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "tagebucheintrag")
public class Tagebucheintrag {

    // Eindeutige ID des Tagebucheintrags
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ID des Benutzers, dem der Eintrag gehört
    @Column(name = "benutzer_id", nullable = false)
    private Long benutzerId;

    // Buch, zu dem der Tagebucheintrag gehört
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "buch_id", nullable = false)
    private Buch buch;

    // Datum des Leseeintrags
    @Column(nullable = false)
    private LocalDate datum;

    // Persönliche Notiz zum Buch
    @Column(length = 2000)
    private String notiz;

    // Anzahl der gelesenen Seiten
    @Column(nullable = false)
    private Integer geleseneSeiten;

    // Initialisiert einen leeren Eintrag für JPA.
    protected Tagebucheintrag() {
    }

    // Initialisiert einen neuen Tagebucheintrag.
    public Tagebucheintrag(Long benutzerId,
                           Buch buch,
                           LocalDate datum,
                           String notiz,
                           Integer geleseneSeiten) {
        this.benutzerId = benutzerId;
        this.buch = buch;
        this.datum = datum;
        this.notiz = notiz;
        this.geleseneSeiten = geleseneSeiten;
    }

    // Gibt den Wert für ID zurück.
    public Long getId() {
        return id;
    }

    // Gibt den Wert für Benutzer-ID zurück.
    public Long getBenutzerId() {
        return benutzerId;
    }

    // Gibt den Wert für Buch zurück.
    public Buch getBuch() {
        return buch;
    }

    // Gibt den Wert für Datum zurück.
    public LocalDate getDatum() {
        return datum;
    }

    // Gibt den Wert für Notiz zurück.
    public String getNotiz() {
        return notiz;
    }

    // Gibt den Wert für Seitenzahl zurück.
    public Integer getGeleseneSeiten() {
        return geleseneSeiten;
    }

    // Setzt den Wert für Benutzer-ID.
    public void setBenutzerId(Long benutzerId) {
        this.benutzerId = benutzerId;
    }

    // Setzt den Wert für Buch.
    public void setBuch(Buch buch) {
        this.buch = buch;
    }

    // Setzt den Wert für Datum.
    public void setDatum(LocalDate datum) {
        this.datum = datum;
    }

    // Setzt den Wert für Notiz.
    public void setNotiz(String notiz) {
        this.notiz = notiz;
    }

    // Setzt den Wert für Seitenzahl.
    public void setGeleseneSeiten(Integer geleseneSeiten) {
        this.geleseneSeiten = geleseneSeiten;
    }
}