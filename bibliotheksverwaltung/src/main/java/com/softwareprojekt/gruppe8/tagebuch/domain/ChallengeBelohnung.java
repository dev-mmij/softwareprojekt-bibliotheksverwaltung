//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.domain;

import jakarta.persistence.*;
import java.time.LocalDate;

// Speichert eine erhaltene Challenge-Belohnung
@Entity
@Table(
        name = "challenge_belohnung",
        uniqueConstraints = @UniqueConstraint(
                columnNames = {"benutzer_id", "challenge_id"}
        )
)
public class ChallengeBelohnung {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Benutzer, der die Belohnung erhalten hat
    @Column(name = "benutzer_id", nullable = false)
    private Long benutzerId;

    // Zugehörige Challenge
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "challenge_id", nullable = false)
    private Lesechallenge lesechallenge;

    // Erhaltene Punkte
    @Column(nullable = false)
    private Integer punkte;

    // Name des erhaltenen Abzeichens
    @Column(length = 100)
    private String abzeichenName;

    // Datum der Belohnung
    @Column(nullable = false)
    private LocalDate vergebenAm;

    // Konstruktor für JPA
    // Initialisiert ChallengeBelohnung.
    protected ChallengeBelohnung() {
    }

    // Konstruktor für neue Belohnungen
    // Initialisiert ChallengeBelohnung.
    public ChallengeBelohnung(
            Long benutzerId,
            Lesechallenge lesechallenge,
            Integer punkte,
            String abzeichenName,
            LocalDate vergebenAm) {

        this.benutzerId = benutzerId;
        this.lesechallenge = lesechallenge;
        this.punkte = punkte;
        this.abzeichenName = abzeichenName;
        this.vergebenAm = vergebenAm;
    }

    // Gibt Id zurück.
    public Long getId() {
        return id;
    }

    // Gibt BenutzerId zurück.
    public Long getBenutzerId() {
        return benutzerId;
    }

    // Gibt Lesechallenge zurück.
    public Lesechallenge getLesechallenge() {
        return lesechallenge;
    }

    // Gibt Punkte zurück.
    public Integer getPunkte() {
        return punkte;
    }

    // Gibt AbzeichenName zurück.
    public String getAbzeichenName() {
        return abzeichenName;
    }

    // Gibt VergebenAm zurück.
    public LocalDate getVergebenAm() {
        return vergebenAm;
    }
}
