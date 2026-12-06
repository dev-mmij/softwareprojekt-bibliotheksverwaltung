//@author Daniil Ovetckii
package com.softwareprojekt.gruppe8.tagebuch.domain;

import jakarta.persistence.*;
import java.time.LocalDate;

// Speichert einmalig erreichte Leseserie-Meilensteine.
@Entity
@Table(name = "leseserie_belohnung", uniqueConstraints = @UniqueConstraint(columnNames = {"benutzer_id", "tage"}))
public class LeseserieBelohnung {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "benutzer_id", nullable = false)
    private Long benutzerId;
    @Column(nullable = false)
    private int tage;
    @Column(nullable = false)
    private int punkte;
    @Column(name = "abzeichen_name", nullable = false)
    private String abzeichenName;
    @Column(name = "vergeben_am", nullable = false)
    private LocalDate vergebenAm;

    // Initialisiert die Entität für JPA.
    protected LeseserieBelohnung() {}
    // Gibt die erreichte Stufe zurück.
    public int getTage() { return tage; }
    // Gibt die vergebenen Punkte zurück.
    public int getPunkte() { return punkte; }
    // Gibt den Namen des Abzeichens zurück.
    public String getAbzeichenName() { return abzeichenName; }
    // Gibt das Vergabedatum zurück.
    public LocalDate getVergebenAm() { return vergebenAm; }
}
